package br.com.fiap.hospital.appointment.infra.database.repository;

import br.com.fiap.hospital.appointment.infra.database.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {
    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<UserJpaEntity> findById(Long id);

    @EntityGraph(attributePaths = "roles")
    Optional<UserJpaEntity> findByEmail(String email);

    @Query("select u.passwordHash from UserJpaEntity u where u.email = :email")
    Optional<String> findPasswordHash(String email);
}
