package br.com.fiap.hospital.appointment.infra.database.entity;

import br.com.fiap.hospital.appointment.domain.entity.Role;
import jakarta.persistence.*;

import java.util.Set;

@Entity
@Table(name = "hospital_user")
public class UserJpaEntity {
    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 200)
    private String email;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @ElementCollection
    @CollectionTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role_name", nullable = false, length = 20)
    private Set<Role> roles;

    protected UserJpaEntity() {}

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public Set<Role> getRoles() { return roles; }
}
