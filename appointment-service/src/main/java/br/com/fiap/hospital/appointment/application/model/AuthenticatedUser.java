package br.com.fiap.hospital.appointment.application.model;

import br.com.fiap.hospital.appointment.domain.entity.Role;

import java.util.Set;

public record AuthenticatedUser(
        Long id,
        String name,
        String email,
        Set<Role> roles
) {
}
