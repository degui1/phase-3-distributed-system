package br.com.fiap.hospital.appointment.application.security;

import br.com.fiap.hospital.appointment.application.model.AuthenticatedUser;
import br.com.fiap.hospital.appointment.application.model.TokenData;

public interface TokenProvider {
    TokenData generate(AuthenticatedUser authenticatedUser);
}
