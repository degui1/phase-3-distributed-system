package br.com.fiap.hospital.appointment.infra.http.dto.request.appointment;

public record ClinicalRecordRequest(String diagnosis, String prescriptions, String internalNotes) {}
