package br.com.fiap.hospital.appointment.infra.http.dto.request.appointment;

import java.time.Instant;

public record RescheduleAppointmentRequest(Instant startsAt, Long doctorId) {}
