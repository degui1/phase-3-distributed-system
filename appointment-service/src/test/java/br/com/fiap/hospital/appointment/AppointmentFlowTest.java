package br.com.fiap.hospital.appointment;

import br.com.fiap.hospital.appointment.application.AppointmentService;
import br.com.fiap.hospital.appointment.application.AppointmentStore;
import br.com.fiap.hospital.appointment.application.UserDirectory;
import br.com.fiap.hospital.appointment.domain.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.Role;
import br.com.fiap.hospital.appointment.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static br.com.fiap.hospital.appointment.domain.Appointment.Status.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AppointmentFlowTest {
    private static final Instant SLOT = Instant.parse("2099-01-01T15:00:00Z");
    @Autowired UserDirectory users;
    @Autowired AppointmentStore store;
    @Autowired AppointmentService service;
    @Autowired JdbcTemplate db;
    @Autowired WebApplicationContext context;
    private User doctor;
    private User nurse;
    private MockMvc mvc;

    @BeforeEach
    void prepare() {
        db.update("DELETE FROM clinical_record");
        db.update("DELETE FROM appointment");
        doctor = users.findById(1).orElseThrow();
        nurse = users.findById(2).orElseThrow();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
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
        mvc.perform(post("/appointments").principal(nurse::email).contentType("application/json").content(create))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SCHEDULED"));
        mvc.perform(post("/appointments").principal(doctor::email).contentType("application/json").content(create))
                .andExpect(status().isConflict());
        mvc.perform(post("/appointments").principal(() -> "patient@example.test")
                .contentType("application/json").content(create)).andExpect(status().isForbidden());
        service.create(doctor, 4, 5, null, SLOT);
        mvc.perform(get("/appointments").principal(() -> "patient@example.test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientId").value(3));
        mvc.perform(get("/appointments?patientId=5").principal(() -> "patient@example.test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void validatesParticipants() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(nurse, 2, 3, null, SLOT));
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(nurse, 1, 2, null, SLOT));
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(nurse, 1, 3, 5L, SLOT));
    }

    @Test
    void rollsBackConflictingRescheduleAndPreservesHistory() {
        var original = service.create(nurse, 1, 3, 2L, SLOT);
        var later = SLOT.plusSeconds(3600);
        var busy = service.create(doctor, 4, 3, null, later);
        assertThatThrownBy(() -> service.reschedule(nurse, original.id(), later, null))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(store.find(original.id())).contains(original);
        service.cancel(doctor, busy.id());
        var replacement = service.reschedule(nurse, original.id(), later, 4L);
        assertThat(replacement.previousId()).isEqualTo(original.id());
        assertThat(store.find(original.id()).orElseThrow().status()).isEqualTo(RESCHEDULED);
        service.create(doctor, 1, 3, null, SLOT);
        assertThat(store.list(3L)).hasSize(4);
    }

    @Test
    void onlyTheAssignedDoctorCanWriteTheRecord() {
        var appointment = service.create(nurse, 1, 3, 2L, SLOT);
        var atStart = new AppointmentService(users, store, Clock.fixed(SLOT, ZoneOffset.UTC));
        var notes = new ClinicalRecord("Initial", null, null);
        var other = users.findById(4).orElseThrow();
        assertThatThrownBy(() -> atStart.complete(other, appointment.id(), notes)).isInstanceOf(SecurityException.class);
        assertThat(atStart.complete(doctor, appointment.id(), notes).status()).isEqualTo(COMPLETED);
        assertThatThrownBy(() -> atStart.editRecord(nurse, appointment.id(), notes)).isInstanceOf(SecurityException.class);
        atStart.editRecord(doctor, appointment.id(), new ClinicalRecord("Updated", null, "Private"));
        assertThat(db.queryForObject("SELECT diagnosis FROM clinical_record", String.class)).isEqualTo("Updated");
    }

    @Test
    void concurrentReservationsHaveOneWinnerForEachContestedParticipant() throws Exception {
        race(1, 5, SLOT);
        race(4, 3, SLOT.plusSeconds(3600));
        assertThat(store.list(null)).hasSize(2);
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
            service.create(nurse, doctorId, patientId, null, start);
            return true;
        } catch (DuplicateKeyException conflict) {
            return false;
        }
    }
}
