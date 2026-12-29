package br.com.fiap.hospital.appointment.application;

import br.com.fiap.hospital.appointment.domain.User;

import java.util.Optional;

public interface UserDirectory {
    Optional<User> findById(long id);
    Optional<User> findByEmail(String email);

    // For the authentication adapter only. Never include credentials in HTTP responses.
    Optional<String> findPasswordHash(String email);
}
