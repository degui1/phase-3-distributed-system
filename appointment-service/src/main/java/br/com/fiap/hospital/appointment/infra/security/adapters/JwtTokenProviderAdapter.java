package br.com.fiap.hospital.appointment.infra.security.adapters;

import br.com.fiap.hospital.appointment.application.model.AuthenticatedUser;
import br.com.fiap.hospital.appointment.application.model.TokenData;
import br.com.fiap.hospital.appointment.application.security.TokenProvider;
import br.com.fiap.hospital.appointment.infra.configuration.properties.JwtProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
public class JwtTokenProviderAdapter implements TokenProvider {

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final JwtProperties properties;

    public JwtTokenProviderAdapter(
            JwtEncoder jwtEncoder,

            JwtProperties properties,

            Clock clock
    ) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public TokenData generate(AuthenticatedUser user) {
        Instant issuedAt = Instant.now(clock);
        Instant expiresAt = issuedAt.plusSeconds(properties.expirationSeconds().toSeconds());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("roles", user.roles()
                        .stream()
                        .map(Enum::name)
                        .toList()
                )
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        String accessToken = jwtEncoder
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();

        return new TokenData(
                accessToken,
                properties.expirationSeconds().toSeconds()
        );
    }
}
