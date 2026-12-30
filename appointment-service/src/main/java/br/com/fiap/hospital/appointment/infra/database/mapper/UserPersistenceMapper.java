package br.com.fiap.hospital.appointment.infra.database.mapper;

import br.com.fiap.hospital.appointment.domain.entity.User;
import br.com.fiap.hospital.appointment.infra.database.entity.UserJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class UserPersistenceMapper {
    public User toDomain(UserJpaEntity entity) {
        return new User(entity.getId(), entity.getEmail(), entity.getDisplayName(), entity.getRoles());
    }
}
