package br.com.fiap.hospital.appointment.infra.http.controllers;

import br.com.fiap.hospital.appointment.application.usecase.AppointmentUseCase;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.exception.InvalidCredentialsException;
import br.com.fiap.hospital.appointment.infra.http.dto.request.appointment.ClinicalRecordRequest;
import br.com.fiap.hospital.appointment.infra.http.dto.request.appointment.CreateAppointmentRequest;
import br.com.fiap.hospital.appointment.infra.http.dto.request.appointment.RescheduleAppointmentRequest;
import br.com.fiap.hospital.appointment.infra.http.dto.response.AppointmentResponse;
import br.com.fiap.hospital.appointment.infra.http.mapper.AppointmentResponseMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {
    private final AppointmentUseCase appointmentUseCase;
    private final AppointmentResponseMapper mapper;

    public AppointmentController(AppointmentUseCase appointmentUseCase, AppointmentResponseMapper mapper) {
        this.appointmentUseCase = appointmentUseCase;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<List<AppointmentResponse>> list(
            Authentication authentication, @RequestParam(required = false) Long patientId) {
        var appointments = appointmentUseCase.list(authenticatedUserId(authentication), patientId);
        return ResponseEntity.ok(appointments.stream().map(mapper::toResponse).toList());
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> create(
            Authentication authentication, @RequestBody CreateAppointmentRequest request) {
        var created = appointmentUseCase.create(authenticatedUserId(authentication), request.doctorId(),
                request.patientId(), request.nurseId(), request.startsAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(created));
    }

    @PostMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> reschedule(
            Authentication authentication, @PathVariable UUID id, @RequestBody RescheduleAppointmentRequest request) {
        var replacement = appointmentUseCase.reschedule(authenticatedUserId(authentication), id,
                request.startsAt(), request.doctorId());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(replacement));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<AppointmentResponse> cancel(Authentication authentication, @PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(appointmentUseCase.cancel(authenticatedUserId(authentication), id)));
    }

    @PostMapping("/{id}/no-show")
    public ResponseEntity<AppointmentResponse> absent(Authentication authentication, @PathVariable UUID id) {
        var absent = appointmentUseCase.markAbsent(authenticatedUserId(authentication), id);
        return ResponseEntity.ok(mapper.toResponse(absent));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<AppointmentResponse> complete(
            Authentication authentication, @PathVariable UUID id, @RequestBody ClinicalRecordRequest request) {
        var completed = appointmentUseCase.complete(authenticatedUserId(authentication), id, toRecord(request));
        return ResponseEntity.ok(mapper.toResponse(completed));
    }

    @PutMapping("/{id}/clinical-record")
    public ResponseEntity<Void> edit(
            Authentication authentication, @PathVariable UUID id, @RequestBody ClinicalRecordRequest request) {
        appointmentUseCase.editRecord(authenticatedUserId(authentication), id, toRecord(request));
        return ResponseEntity.noContent().build();
    }

    private ClinicalRecord toRecord(ClinicalRecordRequest request) {
        return new ClinicalRecord(request.diagnosis(), request.prescriptions(), request.internalNotes());
    }

    private long authenticatedUserId(Authentication authentication) {
        if (authentication == null) throw new InvalidCredentialsException();
        try {
            return Long.parseLong(authentication.getName());
        } catch (NumberFormatException invalidSubject) {
            throw new InvalidCredentialsException();
        }
    }
}
