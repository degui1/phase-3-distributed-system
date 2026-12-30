package br.com.fiap.hospital.appointment.infra.http.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AppointmentResponse(UUID id, long doctorId, long patientId, Long nurseId,
                                  Instant startsAt, String status, UUID previousId) {}
