package br.com.fiap.hospital.appointment.application.repository;

import br.com.fiap.hospital.appointment.domain.entity.Appointment;
import br.com.fiap.hospital.appointment.domain.entity.ClinicalRecord;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository {
    Optional<Appointment> find(UUID id);
    List<Appointment> list(Long patientId);
    void insert(Appointment appointment);
    void transition(Appointment appointment);
    void replace(Appointment original, Appointment replacement);
    void complete(Appointment appointment, ClinicalRecord record);
    void editRecord(UUID id, ClinicalRecord record);
}
