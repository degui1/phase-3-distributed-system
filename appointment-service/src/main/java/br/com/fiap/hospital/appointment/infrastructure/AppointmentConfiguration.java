package br.com.fiap.hospital.appointment.infrastructure;

import br.com.fiap.hospital.appointment.application.AppointmentService;
import br.com.fiap.hospital.appointment.application.AppointmentStore;
import br.com.fiap.hospital.appointment.application.UserDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class AppointmentConfiguration {
    @Bean
    Clock appointmentClock() {
        return Clock.systemUTC();
    }

    @Bean
    AppointmentService appointmentService(UserDirectory users, AppointmentStore store, Clock clock) {
        return new AppointmentService(users, store, clock);
    }
}
