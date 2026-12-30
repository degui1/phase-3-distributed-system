package br.com.fiap.hospital.appointment;

import br.com.fiap.hospital.appointment.application.repository.AppointmentRepository;
import br.com.fiap.hospital.appointment.application.repository.UserRepository;
import br.com.fiap.hospital.appointment.application.usecase.AppointmentUseCase;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.entity.Role;
import br.com.fiap.hospital.appointment.domain.exception.ConflictException;
import br.com.fiap.hospital.appointment.domain.services.AppointmentService;
import br.com.fiap.hospital.appointment.infra.database.repository.AppointmentJpaRepository;
import br.com.fiap.hospital.appointment.infra.database.repository.ClinicalRecordJpaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static br.com.fiap.hospital.appointment.domain.entity.Appointment.Status.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AppointmentFlowTest {
    private static final Instant SLOT = Instant.parse("2099-01-01T15:00:00Z");
    @Autowired UserRepository users;
    @Autowired AppointmentRepository store;
    @Autowired AppointmentUseCase service;
    @Autowired AppointmentJpaRepository appointments;
    @Autowired ClinicalRecordJpaRepository records;
    @Autowired WebApplicationContext context;
    private static final long DOCTOR = 1;
    private static final long NURSE = 2;
    private MockMvc mvc;

    @BeforeEach
    void prepare() {
        records.deleteAllInBatch();
        appointments.deleteAllInBatch();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void looksUpSeedAccountsWithoutExposingCredentials() {
        var dual = users.findByEmail(" DUAL@example.test ").orElseThrow();
        assertThat(dual.roles()).containsExactlyInAnyOrder(Role.DOCTOR, Role.PATIENT);
        assertThat(users.findPasswordHash(dual.email())).get().asString().startsWith("$2a$");
        assertThat(users.findByEmail("unknown@example.test")).isEmpty();
    }

    @Test
    void requiresAnAuthenticatedIdentityAndScopesThePatientView() throws Exception {
        mvc.perform(get("/appointments")).andExpect(status().isUnauthorized());
        var create = """
                {"doctorId":1,"patientId":3,"nurseId":2,"startsAt":"2099-01-01T15:00:00Z"}
                """;
        mvc.perform(post("/appointments").with(user("2")).contentType("application/json").content(create))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SCHEDULED"));
        mvc.perform(post("/appointments").with(user("1")).contentType("application/json").content(create))
                .andExpect(status().isConflict());
        mvc.perform(post("/appointments").with(user("3"))
                .contentType("application/json").content(create)).andExpect(status().isForbidden());
        service.create(DOCTOR, 4, 5, null, SLOT);
        mvc.perform(get("/appointments").with(user("3")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientId").value(3));
        mvc.perform(get("/appointments?patientId=5").with(user("3")))
                .andExpect(status().isForbidden());
    }

    @Test
    void validatesParticipants() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(NURSE, 2, 3, null, SLOT));
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(NURSE, 1, 2, null, SLOT));
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(NURSE, 1, 3, 5L, SLOT));
    }

    @Test
    void rollsBackConflictingRescheduleAndPreservesHistory() {
        var original = service.create(NURSE, 1, 3, 2L, SLOT);
        var later = SLOT.plusSeconds(3600);
        var busy = service.create(DOCTOR, 4, 3, null, later);
        assertThatThrownBy(() -> service.reschedule(NURSE, original.id(), later, null))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(store.find(original.id())).contains(original);
        service.cancel(DOCTOR, busy.id());
        var replacement = service.reschedule(NURSE, original.id(), later, 4L);
        assertThat(replacement.previousId()).isEqualTo(original.id());
        assertThat(store.find(original.id()).orElseThrow().status()).isEqualTo(RESCHEDULED);
        service.create(DOCTOR, 1, 3, null, SLOT);
        assertThat(store.list(3L)).hasSize(4);
    }

    @Test
    void onlyTheAssignedDoctorCanWriteTheRecord() {
        var appointment = service.create(NURSE, 1, 3, 2L, SLOT);
        var atStart = new AppointmentService(users, store, Clock.fixed(SLOT, ZoneOffset.UTC));
        var notes = new ClinicalRecord("Initial", null, null);
        var other = users.findById(4).orElseThrow();
        assertThatThrownBy(() -> atStart.complete(other.id(), appointment.id(), notes)).isInstanceOf(SecurityException.class);
        assertThat(atStart.complete(DOCTOR, appointment.id(), notes).status()).isEqualTo(COMPLETED);
        assertThatThrownBy(() -> atStart.editRecord(NURSE, appointment.id(), notes)).isInstanceOf(SecurityException.class);
        atStart.editRecord(DOCTOR, appointment.id(), new ClinicalRecord("Updated", null, "Private"));
        var saved = records.findById(appointment.id()).orElseThrow();
        assertThat(saved.getDiagnosis()).isEqualTo("Updated");
        assertThat(saved.getInternalNotes()).isEqualTo("Private");
        assertThat(saved.getPrescriptions()).isEmpty();
    }

    @Test
    void concurrentReservationsHaveOneWinnerForEachContestedParticipant() throws Exception {
        race(1, 5, SLOT);
        race(4, 3, SLOT.plusSeconds(3600));
        assertThat(store.list(null)).hasSize(2);
    }

    @Test
    void onlyOneConcurrentCancellationCanCloseTheAppointment() throws Exception {
        var original = service.create(NURSE, 1, 3, null, SLOT);
        var cancelled = original.transition(CANCELLED, SLOT.minusSeconds(1));
        var gate = new CyclicBarrier(2);
        Callable<Boolean> cancel = () -> {
            gate.await(5, TimeUnit.SECONDS);
            try {
                store.transition(cancelled);
                return true;
            } catch (ConflictException alreadyClosed) {
                return false;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(cancel);
            var second = pool.submit(cancel);
            assertThat(first.get(10, TimeUnit.SECONDS)).isNotEqualTo(second.get(10, TimeUnit.SECONDS));
        }
        assertThat(store.find(original.id())).contains(cancelled);
    }

    private void race(long doctorId, long patientId, Instant start) throws Exception {
        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> reserve(gate, 1, 3, start));
            var second = pool.submit(() -> reserve(gate, doctorId, patientId, start));
            assertThat(first.get(10, TimeUnit.SECONDS)).isNotEqualTo(second.get(10, TimeUnit.SECONDS));
        }
    }

    private boolean reserve(CyclicBarrier gate, long doctorId, long patientId, Instant start) throws Exception {
        gate.await(5, TimeUnit.SECONDS);
        try {
            service.create(NURSE, doctorId, patientId, null, start);
            return true;
        } catch (DuplicateKeyException conflict) {
            return false;
        }
    }
}
