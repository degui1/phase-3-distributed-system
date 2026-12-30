package br.com.fiap.hospital.appointment.infra.database.repository;

import br.com.fiap.hospital.appointment.infra.database.entity.ClinicalRecordJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ClinicalRecordJpaRepository extends JpaRepository<ClinicalRecordJpaEntity, UUID> {
}
