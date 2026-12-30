package br.com.fiap.hospital.appointment.domain.entity;

import java.util.Set;

public record User(long id, String email, String displayName, Set<Role> roles) {
    public User {
        roles = Set.copyOf(roles);
    }

    public boolean has(Role role) {
        return roles.contains(role);
    }
}
