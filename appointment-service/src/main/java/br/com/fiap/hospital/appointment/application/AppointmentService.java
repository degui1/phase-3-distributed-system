package br.com.fiap.hospital.appointment.application;

import br.com.fiap.hospital.appointment.domain.Appointment;
import br.com.fiap.hospital.appointment.domain.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.Role;
import br.com.fiap.hospital.appointment.domain.User;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static br.com.fiap.hospital.appointment.domain.Appointment.Status.*;

public final class AppointmentService {
    private final UserDirectory users;
    private final AppointmentStore store;
    private final Clock clock;

    public AppointmentService(UserDirectory users, AppointmentStore store, Clock clock) {
        this.users = users;
        this.store = store;
        this.clock = clock;
    }

    public List<Appointment> list(User actor, Long patientId) {
        if (actor.has(Role.DOCTOR) || actor.has(Role.NURSE)) {
            return store.list(patientId);
        }
        if (!actor.has(Role.PATIENT) || (patientId != null && patientId != actor.id())) {
            throw new SecurityException();
        }
        return store.list(actor.id());
    }

    public Appointment create(User actor, long doctor, long patient, Long nurse, Instant start) {
        requireStaff(actor);
        requireRole(doctor, Role.DOCTOR);
        requireRole(patient, Role.PATIENT);
        if (nurse != null) requireRole(nurse, Role.NURSE);
        var appointment = Appointment.schedule(doctor, patient, nurse, start, clock.instant(), null);
        store.insert(appointment);
        return appointment;
    }

    public Appointment reschedule(User actor, UUID id, Instant start, Long doctorId) {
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

    public Appointment cancel(User actor, UUID id) {
        return close(actor, id, CANCELLED);
    }

    public Appointment markAbsent(User actor, UUID id) {
        return close(actor, id, NO_SHOW);
    }

    public Appointment complete(User actor, UUID id, ClinicalRecord record) {
        var appointment = ownedBy(actor, id).transition(COMPLETED, clock.instant());
        store.complete(appointment, record);
        return appointment;
    }

    public void editRecord(User actor, UUID id, ClinicalRecord record) {
        if (ownedBy(actor, id).status() != COMPLETED) {
            throw new IllegalStateException("Only completed appointments have a clinical record.");
        }
        store.editRecord(id, record);
    }

    private Appointment close(User actor, UUID id, Appointment.Status status) {
        requireStaff(actor);
        var appointment = get(id).transition(status, clock.instant());
        store.transition(appointment);
        return appointment;
    }

    private Appointment ownedBy(User actor, UUID id) {
        if (!actor.has(Role.DOCTOR)) throw new SecurityException();
        var appointment = get(id);
        if (appointment.doctorId() != actor.id()) throw new SecurityException();
        return appointment;
    }

    private Appointment get(UUID id) {
        return store.find(id).orElseThrow(NoSuchElementException::new);
    }

    private void requireRole(long id, Role role) {
        if (users.findById(id).filter(user -> user.has(role)).isEmpty()) {
            throw new IllegalArgumentException("Invalid participant for role " + role);
        }
    }

    private static void requireStaff(User actor) {
        if (!actor.has(Role.DOCTOR) && !actor.has(Role.NURSE)) throw new SecurityException();
    }
}
