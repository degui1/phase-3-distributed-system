package br.com.fiap.hospital.appointment.application.usecase;

import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AppointmentUseCase {
    List<Appointment> list(long authenticatedUserId, Long patientId);
    Appointment create(long authenticatedUserId, long doctor, long patient, Long nurse, Instant start);
    Appointment reschedule(long authenticatedUserId, UUID id, Instant start, Long doctorId);
    Appointment cancel(long authenticatedUserId, UUID id);
    Appointment markAbsent(long authenticatedUserId, UUID id);
    Appointment complete(long authenticatedUserId, UUID id, ClinicalRecord record);
    void editRecord(long authenticatedUserId, UUID id, ClinicalRecord record);
}
