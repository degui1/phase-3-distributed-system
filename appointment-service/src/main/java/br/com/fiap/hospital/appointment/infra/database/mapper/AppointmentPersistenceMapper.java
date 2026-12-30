package br.com.fiap.hospital.appointment.infra.database.mapper;

import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.infra.database.entity.AppointmentJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AppointmentPersistenceMapper {
    public Appointment toDomain(AppointmentJpaEntity entity) {
        return new Appointment(entity.getId(), entity.getDoctorId(), entity.getPatientId(),
                entity.getNurseId(), entity.getStartsAt(), entity.getStatus(), entity.getPreviousId());
    }

    public AppointmentJpaEntity toJpaEntity(Appointment appointment) {
        return new AppointmentJpaEntity(appointment.id(), appointment.doctorId(), appointment.patientId(),
                appointment.nurseId(), appointment.startsAt(), appointment.status(), appointment.previousId());
    }
}
