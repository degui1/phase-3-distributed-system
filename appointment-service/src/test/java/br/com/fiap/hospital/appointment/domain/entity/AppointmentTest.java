package br.com.fiap.hospital.appointment.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static br.com.fiap.hospital.appointment.domain.entity.Appointment.Status.*;
import static org.assertj.core.api.Assertions.*;

class AppointmentTest {
    private final Instant start = Instant.parse("2030-08-01T12:00:00Z");
    private final Appointment appointment = Appointment.schedule(1, 3, null, start, start.minusSeconds(1), null);

    @Test
    void requiresFutureWholeHours() {
        for (Instant invalid : new Instant[]{start, start.minusSeconds(3600), start.plusSeconds(1),
                start.plusSeconds(1800), start.plusNanos(1)}) {
            assertThatIllegalArgumentException().isThrownBy(() ->
                    Appointment.schedule(1, 3, null, invalid, start, null));
        }
    }

    @Test
    void enforcesStartBoundaryAndTerminalStates() {
        for (var status : new Appointment.Status[]{CANCELLED, RESCHEDULED}) {
            assertThatIllegalStateException().isThrownBy(() -> appointment.transition(status, start));
            var closed = appointment.transition(status, start.minusSeconds(1));
            assertThatIllegalStateException().isThrownBy(() -> closed.transition(COMPLETED, start));
        }
        assertThatIllegalStateException().isThrownBy(() -> appointment.transition(COMPLETED, start.minusSeconds(1)));
        assertThat(appointment.transition(COMPLETED, start).status()).isEqualTo(COMPLETED);
    }

    @Test
    void absenceRequiresStrictlyMoreThanOneHour() {
        assertThatIllegalStateException().isThrownBy(() -> appointment.transition(NO_SHOW, start.plusSeconds(3600)));
        assertThat(appointment.transition(NO_SHOW, start.plusSeconds(3601)).status()).isEqualTo(NO_SHOW);
    }
}
