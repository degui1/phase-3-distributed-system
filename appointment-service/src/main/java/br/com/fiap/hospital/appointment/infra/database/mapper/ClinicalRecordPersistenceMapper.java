package br.com.fiap.hospital.appointment.infra.database.mapper;

import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;
import br.com.fiap.hospital.appointment.infra.database.entity.ClinicalRecordJpaEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ClinicalRecordPersistenceMapper {
    public ClinicalRecordJpaEntity toJpaEntity(UUID appointmentId, ClinicalRecord record) {
        return new ClinicalRecordJpaEntity(appointmentId, record.diagnosis(),
                record.prescriptions(), record.internalNotes());
    }
}
