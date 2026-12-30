package br.com.fiap.hospital.appointment.infra.http.dto.request.appointment;

import java.time.Instant;

public record CreateAppointmentRequest(long doctorId, long patientId, Long nurseId, Instant startsAt) {}
