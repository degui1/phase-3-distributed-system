package br.com.fiap.hospital.appointment.domain.exception;

public class ConflictException extends IllegalStateException {
    public ConflictException(String message) {
        super(message);
    }
}
