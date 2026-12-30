package br.com.fiap.hospital.appointment.infra.database.repository;

import br.com.fiap.hospital.appointment.domain.entity.Appointment.Status;
import br.com.fiap.hospital.appointment.infra.database.entity.AppointmentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface AppointmentJpaRepository extends JpaRepository<AppointmentJpaEntity, UUID> {
    List<AppointmentJpaEntity> findAllByOrderByStartsAtAscIdAsc();
    List<AppointmentJpaEntity> findByPatientIdOrderByStartsAtAscIdAsc(long patientId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AppointmentJpaEntity a set a.status = :nextStatus, a.reserved = :reserved
            where a.id = :id and a.status = :expectedStatus
            """)
    int transition(UUID id, Status expectedStatus, Status nextStatus, Short reserved);
}
