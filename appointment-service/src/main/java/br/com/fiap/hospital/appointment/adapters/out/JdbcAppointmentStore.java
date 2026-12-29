package br.com.fiap.hospital.appointment.adapters.out;

import br.com.fiap.hospital.appointment.application.AppointmentStore;
import br.com.fiap.hospital.appointment.domain.Appointment;
import br.com.fiap.hospital.appointment.domain.ClinicalRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcAppointmentStore implements AppointmentStore {
    private static final RowMapper<Appointment> ROW = (rs, index) -> new Appointment(
            rs.getObject("id", UUID.class), rs.getLong("doctor_id"), rs.getLong("patient_id"),
            rs.getObject("nurse_id", Long.class), rs.getObject("starts_at", OffsetDateTime.class).toInstant(),
            Appointment.Status.valueOf(rs.getString("status")), rs.getObject("previous_id", UUID.class));

    private final JdbcTemplate db;

    JdbcAppointmentStore(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Optional<Appointment> find(UUID id) {
        return db.query("SELECT * FROM appointment WHERE id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public List<Appointment> list(Long patientId) {
        if (patientId == null) {
            return db.query("SELECT * FROM appointment ORDER BY starts_at, id", ROW);
        }
        return db.query("SELECT * FROM appointment WHERE patient_id = ? ORDER BY starts_at, id", ROW, patientId);
    }

    @Override
    public void insert(Appointment a) {
        db.update("""
                INSERT INTO appointment (id, doctor_id, patient_id, nurse_id, starts_at, status, previous_id, reserved)
                VALUES (?, ?, ?, ?, ?, 'SCHEDULED', ?, 1)
                """, a.id(), a.doctorId(), a.patientId(), a.nurseId(),
                a.startsAt().atOffset(ZoneOffset.UTC), a.previousId());
    }

    @Override
    public void transition(Appointment a) {
        Integer reserved = switch (a.status()) {
            case CANCELLED, RESCHEDULED -> null;
            default -> 1;
        };
        int changed = db.update("""
                UPDATE appointment SET status = ?, reserved = ?
                WHERE id = ? AND status = 'SCHEDULED'
                """, a.status().name(), reserved, a.id());
        if (changed != 1) throw new IllegalStateException("Appointment already changed.");
    }

    @Override
    @Transactional
    public void replace(Appointment original, Appointment replacement) {
        transition(original);
        insert(replacement);
    }

    @Override
    @Transactional
    public void complete(Appointment appointment, ClinicalRecord record) {
        transition(appointment);
        db.update("""
                INSERT INTO clinical_record (appointment_id, diagnosis, prescriptions, internal_notes)
                VALUES (?, ?, ?, ?)
                """, appointment.id(), record.diagnosis(), record.prescriptions(), record.internalNotes());
    }

    @Override
    public void editRecord(UUID id, ClinicalRecord record) {
        int changed = db.update("""
                UPDATE clinical_record SET diagnosis = ?, prescriptions = ?, internal_notes = ?
                WHERE appointment_id = ?
                """, record.diagnosis(), record.prescriptions(), record.internalNotes(), id);
        if (changed != 1) throw new IllegalStateException("Missing clinical record.");
    }
}
