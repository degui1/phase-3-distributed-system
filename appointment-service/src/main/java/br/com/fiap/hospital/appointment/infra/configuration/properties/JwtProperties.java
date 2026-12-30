package br.com.fiap.hospital.appointment.infra.configuration.properties;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        @NotBlank
        String secret,

        @NotBlank
        String issuer,

        @NotBlank @Positive
        Duration expirationSeconds
){

}
