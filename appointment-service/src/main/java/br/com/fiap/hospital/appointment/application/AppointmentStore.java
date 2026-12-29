package br.com.fiap.hospital.appointment.application;

import br.com.fiap.hospital.appointment.domain.Appointment;
import br.com.fiap.hospital.appointment.domain.ClinicalRecord;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentStore {
    Optional<Appointment> find(UUID id);
    List<Appointment> list(Long patientId);
    void insert(Appointment appointment);
    void transition(Appointment appointment);
    void replace(Appointment original, Appointment replacement);
    void complete(Appointment appointment, ClinicalRecord record);
    void editRecord(UUID id, ClinicalRecord record);
}
