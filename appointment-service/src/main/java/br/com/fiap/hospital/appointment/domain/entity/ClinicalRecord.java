package br.com.fiap.hospital.appointment.domain.entity;

import br.com.fiap.hospital.appointment.domain.exception.BusinessRuleException;

public record ClinicalRecord(String diagnosis, String prescriptions, String internalNotes) {
    public ClinicalRecord {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new BusinessRuleException("A diagnosis is required.");
        }
        prescriptions = prescriptions == null ? "" : prescriptions;
        internalNotes = internalNotes == null ? "" : internalNotes;
    }
}
