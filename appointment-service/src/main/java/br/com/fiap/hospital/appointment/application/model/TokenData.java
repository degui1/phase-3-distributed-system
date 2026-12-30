package br.com.fiap.hospital.appointment.application.model;

public record TokenData(
        String accessToken,
        Long expiresIn
) {
}
