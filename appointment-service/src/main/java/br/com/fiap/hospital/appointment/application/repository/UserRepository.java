package br.com.fiap.hospital.appointment.application.repository;

import br.com.fiap.hospital.appointment.domain.entity.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(long id);
    Optional<User> findByEmail(String email);

    // For the authentication adapter only. Never include credentials in HTTP responses.
    Optional<String> findPasswordHash(String email);
}
