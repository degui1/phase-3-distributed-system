package br.com.fiap.hospital.appointment.domain.services;

import br.com.fiap.hospital.appointment.application.repository.AppointmentRepository;
import br.com.fiap.hospital.appointment.application.repository.UserRepository;
import br.com.fiap.hospital.appointment.application.usecase.AppointmentUseCase;
import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.entity.Role;
import br.com.fiap.hospital.appointment.domain.entity.User;
import br.com.fiap.hospital.appointment.domain.exception.*;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static br.com.fiap.hospital.appointment.domain.entity.Appointment.Status.*;

public final class AppointmentService implements AppointmentUseCase {
    private final UserRepository users;
    private final AppointmentRepository store;
    private final Clock clock;

    public AppointmentService(UserRepository users, AppointmentRepository store, Clock clock) {
        this.users = users;
        this.store = store;
        this.clock = clock;
    }

    @Override
    public List<Appointment> list(long authenticatedUserId, Long patientId) {
        User actor = actor(authenticatedUserId);
        if (actor.has(Role.DOCTOR) || actor.has(Role.NURSE)) {
            return store.list(patientId);
        }
        if (!actor.has(Role.PATIENT) || (patientId != null && patientId != actor.id())) {
            throw new ForbiddenOperationException();
        }
        return store.list(actor.id());
    }

    @Override
    public Appointment create(long authenticatedUserId, long doctor, long patient, Long nurse, Instant start) {
        User actor = actor(authenticatedUserId);
        requireStaff(actor);
        requireRole(doctor, Role.DOCTOR);
        requireRole(patient, Role.PATIENT);
        if (nurse != null) requireRole(nurse, Role.NURSE);
        var appointment = Appointment.schedule(doctor, patient, nurse, start, clock.instant(), null);
        store.insert(appointment);
        return appointment;
    }

    @Override
    public Appointment reschedule(long authenticatedUserId, UUID id, Instant start, Long doctorId) {
        User actor = actor(authenticatedUserId);
        requireStaff(actor);
        var now = clock.instant();
        var original = get(id).transition(RESCHEDULED, now);
        long doctor = doctorId == null ? original.doctorId() : doctorId;
        requireRole(doctor, Role.DOCTOR);
        var replacement = Appointment.schedule(doctor, original.patientId(), original.nurseId(),
                start, now, id);
        store.replace(original, replacement);
        return replacement;
    }

    @Override
    public Appointment cancel(long authenticatedUserId, UUID id) {
        User actor = actor(authenticatedUserId);
        return close(actor, id, CANCELLED);
    }

    @Override
    public Appointment markAbsent(long authenticatedUserId, UUID id) {
        User actor = actor(authenticatedUserId);
        return close(actor, id, NO_SHOW);
    }

    @Override
    public Appointment complete(long authenticatedUserId, UUID id, ClinicalRecord record) {
        User actor = actor(authenticatedUserId);
        var appointment = ownedBy(actor, id).transition(COMPLETED, clock.instant());
        store.complete(appointment, record);
        return appointment;
    }

    @Override
    public void editRecord(long authenticatedUserId, UUID id, ClinicalRecord record) {
        User actor = actor(authenticatedUserId);
        if (ownedBy(actor, id).status() != COMPLETED) {
            throw new ConflictException("Only completed appointments have a clinical record.");
        }
        store.editRecord(id, record);
    }

    private User actor(long id) {
        return users.findById(id).orElseThrow(InvalidCredentialsException::new);
    }

    private Appointment close(User actor, UUID id, Appointment.Status status) {
        requireStaff(actor);
        var appointment = get(id).transition(status, clock.instant());
        store.transition(appointment);
        return appointment;
    }

    private Appointment ownedBy(User actor, UUID id) {
        if (!actor.has(Role.DOCTOR)) throw new ForbiddenOperationException();
        var appointment = get(id);
        if (appointment.doctorId() != actor.id()) throw new ForbiddenOperationException();
        return appointment;
    }

    private Appointment get(UUID id) {
        return store.find(id).orElseThrow(ResourceNotFoundException::new);
    }

    private void requireRole(long id, Role role) {
        if (users.findById(id).filter(user -> user.has(role)).isEmpty()) {
            throw new BusinessRuleException("Invalid participant for role " + role);
        }
    }

    private static void requireStaff(User actor) {
        if (!actor.has(Role.DOCTOR) && !actor.has(Role.NURSE)) throw new ForbiddenOperationException();
    }
}
