package br.com.fiap.hospital.appointment.infra.database.adapters;

import br.com.fiap.hospital.appointment.application.repository.AppointmentRepository;
import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.exception.ConflictException;
import br.com.fiap.hospital.appointment.infra.database.entity.AppointmentJpaEntity;
import br.com.fiap.hospital.appointment.infra.database.mapper.AppointmentPersistenceMapper;
import br.com.fiap.hospital.appointment.infra.database.mapper.ClinicalRecordPersistenceMapper;
import br.com.fiap.hospital.appointment.infra.database.repository.AppointmentJpaRepository;
import br.com.fiap.hospital.appointment.infra.database.repository.ClinicalRecordJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class AppointmentPersistenceAdapter implements AppointmentRepository {
    private final AppointmentJpaRepository appointments;
    private final ClinicalRecordJpaRepository records;
    private final AppointmentPersistenceMapper mapper;
    private final ClinicalRecordPersistenceMapper recordMapper;

    public AppointmentPersistenceAdapter(AppointmentJpaRepository appointments, ClinicalRecordJpaRepository records,
                                         AppointmentPersistenceMapper mapper, ClinicalRecordPersistenceMapper recordMapper) {
        this.appointments = appointments;
        this.records = records;
        this.mapper = mapper;
        this.recordMapper = recordMapper;
    }

    @Override
    public Optional<Appointment> find(UUID id) {
        return appointments.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Appointment> list(Long patientId) {
        var results = patientId == null
                ? appointments.findAllByOrderByStartsAtAscIdAsc()
                : appointments.findByPatientIdOrderByStartsAtAscIdAsc(patientId);
        return results.stream().map(mapper::toDomain).toList();
    }

    @Override
    public void insert(Appointment appointment) {
        try {
            appointments.saveAndFlush(mapper.toJpaEntity(appointment));
        } catch (DataIntegrityViolationException error) {
            // PostgreSQL and H2 report unique constraint violations with SQLSTATE 23505.
            if (error.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new DuplicateKeyException("The requested slot is unavailable.", error);
            }
            throw error;
        }
    }

    @Override
    @Transactional
    public void transition(Appointment appointment) {
        int changed = appointments.transition(appointment.id(), Appointment.Status.SCHEDULED,
                appointment.status(), AppointmentJpaEntity.reservationFor(appointment.status()));
        if (changed != 1) throw new ConflictException("Appointment already changed.");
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
        records.save(recordMapper.toJpaEntity(appointment.id(), record));
    }

    @Override
    @Transactional
    public void editRecord(UUID id, ClinicalRecord record) {
        var current = records.findById(id).orElseThrow(() -> new ConflictException("Missing clinical record."));
        current.update(record.diagnosis(), record.prescriptions(), record.internalNotes());
    }
}
