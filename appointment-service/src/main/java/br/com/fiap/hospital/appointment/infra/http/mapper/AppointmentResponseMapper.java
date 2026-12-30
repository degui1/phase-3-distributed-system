package br.com.fiap.hospital.appointment.infra.http.mapper;

import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.infra.http.dto.response.AppointmentResponse;

import org.springframework.stereotype.Component;

@Component
public class AppointmentResponseMapper {
    public AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(appointment.id(), appointment.doctorId(), appointment.patientId(),
                appointment.nurseId(), appointment.startsAt(), appointment.status().name(), appointment.previousId());
    }
}
