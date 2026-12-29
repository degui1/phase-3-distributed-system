package br.com.fiap.hospital.appointment.adapters.in.web;

import br.com.fiap.hospital.appointment.application.AppointmentService;
import br.com.fiap.hospital.appointment.application.UserDirectory;
import br.com.fiap.hospital.appointment.domain.Appointment;
import br.com.fiap.hospital.appointment.domain.ClinicalRecord;
import br.com.fiap.hospital.appointment.domain.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/appointments")
class AppointmentController {
    record Create(long doctorId, long patientId, Long nurseId, Instant startsAt) {}
    record Reschedule(Instant startsAt, Long doctorId) {}
    record Notes(String diagnosis, String prescriptions, String internalNotes) {
        ClinicalRecord toDomain() {
            return new ClinicalRecord(diagnosis, prescriptions, internalNotes);
        }
    }

    private final AppointmentService service;
    private final UserDirectory users;

    AppointmentController(AppointmentService service, UserDirectory users) {
        this.service = service;
        this.users = users;
    }

    // Security exercise: the authenticated principal's name must be the account email.
    private User actor(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @GetMapping
    List<Appointment> list(Principal principal, @RequestParam(required = false) Long patientId) {
        return service.list(actor(principal), patientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Appointment create(Principal principal, @RequestBody Create request) {
        return service.create(actor(principal), request.doctorId(), request.patientId(),
                request.nurseId(), request.startsAt());
    }

    @PostMapping("/{id}/reschedule")
    @ResponseStatus(HttpStatus.CREATED)
    Appointment reschedule(Principal principal, @PathVariable UUID id, @RequestBody Reschedule request) {
        return service.reschedule(actor(principal), id, request.startsAt(), request.doctorId());
    }

    @PostMapping("/{id}/cancel")
    Appointment cancel(Principal principal, @PathVariable UUID id) {
        return service.cancel(actor(principal), id);
    }

    @PostMapping("/{id}/no-show")
    Appointment absent(Principal principal, @PathVariable UUID id) {
        return service.markAbsent(actor(principal), id);
    }

    @PostMapping("/{id}/complete")
    Appointment complete(Principal principal, @PathVariable UUID id, @RequestBody Notes notes) {
        return service.complete(actor(principal), id, notes.toDomain());
    }

    @PutMapping("/{id}/clinical-record")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void edit(Principal principal, @PathVariable UUID id, @RequestBody Notes notes) {
        service.editRecord(actor(principal), id, notes.toDomain());
    }
}
