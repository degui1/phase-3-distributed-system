package br.com.fiap.hospital.appointment.adapters.out;

import br.com.fiap.hospital.appointment.application.UserDirectory;
import br.com.fiap.hospital.appointment.domain.Role;
import br.com.fiap.hospital.appointment.domain.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;

@Repository
class JdbcUserDirectory implements UserDirectory {
    private static final String LOOKUP = """
            SELECT u.id, u.email, u.display_name, r.role_name FROM hospital_user u
            JOIN user_role r ON u.id = r.user_id WHERE
            """;
    private final JdbcTemplate db;

    JdbcUserDirectory(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Optional<User> findById(long id) {
        return find(LOOKUP + "u.id = ?", id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return find(LOOKUP + "u.email = ?", normalize(email));
    }

    @Override
    public Optional<String> findPasswordHash(String email) {
        return db.queryForList("SELECT password_hash FROM hospital_user WHERE email = ?",
                String.class, normalize(email)).stream().findFirst();
    }

    private String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private Optional<User> find(String query, Object key) {
        return db.query(query, rs -> {
            if (!rs.next()) return Optional.empty();
            long id = rs.getLong("id");
            String email = rs.getString("email");
            String name = rs.getString("display_name");
            var roles = EnumSet.noneOf(Role.class);
            do {
                roles.add(Role.valueOf(rs.getString("role_name")));
            } while (rs.next());
            return Optional.of(new User(id, email, name, roles));
        }, key);
    }
}
