package br.com.fiap.hospital.appointment.infra.configuration;

import br.com.fiap.hospital.appointment.application.repository.AppointmentRepository;
import br.com.fiap.hospital.appointment.application.repository.UserRepository;
import br.com.fiap.hospital.appointment.application.usecase.AppointmentUseCase;
import br.com.fiap.hospital.appointment.domain.services.AppointmentService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppointmentConfiguration {
    @Bean
    Clock appointmentClock() {
        return Clock.systemUTC();
    }

    @Bean
    public AppointmentUseCase appointmentUseCase(UserRepository users, AppointmentRepository store, Clock clock) {
        return new AppointmentService(users, store, clock);
    }
}
