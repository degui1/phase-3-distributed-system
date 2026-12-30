package br.com.fiap.hospital.appointment.infra.database.adapters;

import br.com.fiap.hospital.appointment.application.repository.UserRepository;
import br.com.fiap.hospital.appointment.domain.entity.User;
import br.com.fiap.hospital.appointment.infra.database.mapper.UserPersistenceMapper;
import br.com.fiap.hospital.appointment.infra.database.repository.UserJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

@Component
public class UserPersistenceAdapter implements UserRepository {
    private final UserJpaRepository repository;
    private final UserPersistenceMapper mapper;

    public UserPersistenceAdapter(UserJpaRepository repository, UserPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<User> findById(long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(normalize(email)).map(mapper::toDomain);
    }

    @Override
    public Optional<String> findPasswordHash(String email) {
        return repository.findPasswordHash(normalize(email));
    }

    private String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
