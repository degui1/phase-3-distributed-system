package br.com.fiap.hospital.appointment.domain.exception;

public class BusinessRuleException extends IllegalArgumentException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
