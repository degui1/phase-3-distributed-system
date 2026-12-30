package br.com.fiap.hospital.appointment.domain.entity;

import br.com.fiap.hospital.appointment.domain.exception.BusinessRuleException;
import br.com.fiap.hospital.appointment.domain.exception.ConflictException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public record Appointment(UUID id, long doctorId, long patientId, Long nurseId,
                          Instant startsAt, Status status, UUID previousId) {
    public enum Status { SCHEDULED, CANCELLED, RESCHEDULED, COMPLETED, NO_SHOW }

    public static Appointment schedule(long doctorId, long patientId, Long nurseId,
                                       Instant start, Instant now, UUID previousId) {
        if (start == null || !start.isAfter(now) || !start.equals(start.truncatedTo(ChronoUnit.HOURS))) {
            throw new BusinessRuleException("Choose a future appointment on the hour.");
        }
        return new Appointment(UUID.randomUUID(), doctorId, patientId, nurseId,
                start, Status.SCHEDULED, previousId);
    }

    public Appointment transition(Status next, Instant now) {
        boolean allowed = switch (next) {
            case CANCELLED, RESCHEDULED -> now.isBefore(startsAt);
            case COMPLETED -> !now.isBefore(startsAt);
            case NO_SHOW -> now.isAfter(startsAt.plus(1, ChronoUnit.HOURS));
            case SCHEDULED -> false;
        };
        if (status != Status.SCHEDULED || !allowed) {
            throw new ConflictException("The current status or time prevents this transition.");
        }
        return new Appointment(id, doctorId, patientId, nurseId, startsAt, next, previousId);
    }
}
