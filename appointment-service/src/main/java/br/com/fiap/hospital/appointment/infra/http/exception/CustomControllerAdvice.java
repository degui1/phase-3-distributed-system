package br.com.fiap.hospital.appointment.infra.http.exception;

import br.com.fiap.hospital.appointment.domain.exception.*;
import br.com.fiap.hospital.appointment.infra.http.controllers.AppointmentController;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AppointmentController.class)
public class CustomControllerAdvice {
    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail unauthorized() {
        return ProblemDetail.forStatus(HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail invalid(BusinessRuleException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    ProblemDetail forbidden() {
        return ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail missing() {
        return ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail conflict(ConflictException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ProblemDetail occupied() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The requested slot is unavailable.");
    }
}
