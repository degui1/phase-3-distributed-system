package br.com.fiap.hospital.appointment.domain;

public record ClinicalRecord(String diagnosis, String prescriptions, String internalNotes) {
    public ClinicalRecord {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new IllegalArgumentException("A diagnosis is required.");
        }
        prescriptions = prescriptions == null ? "" : prescriptions;
        internalNotes = internalNotes == null ? "" : internalNotes;
    }
}
