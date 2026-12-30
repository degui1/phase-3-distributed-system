package br.com.fiap.hospital.appointment.infra.database.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "clinical_record")
public class ClinicalRecordJpaEntity {
    @Id
    @Column(name = "appointment_id")
    private UUID appointmentId;

    @Column(nullable = false, columnDefinition = "text")
    private String diagnosis;

    @Column(nullable = false, columnDefinition = "text")
    private String prescriptions;

    @Column(name = "internal_notes", nullable = false, columnDefinition = "text")
    private String internalNotes;

    protected ClinicalRecordJpaEntity() {}

    public ClinicalRecordJpaEntity(UUID appointmentId, String diagnosis, String prescriptions, String internalNotes) {
        this.appointmentId = appointmentId;
        update(diagnosis, prescriptions, internalNotes);
    }

    public void update(String diagnosis, String prescriptions, String internalNotes) {
        this.diagnosis = diagnosis;
        this.prescriptions = prescriptions;
        this.internalNotes = internalNotes;
    }

    public String getDiagnosis() { return diagnosis; }
    public String getPrescriptions() { return prescriptions; }
    public String getInternalNotes() { return internalNotes; }
}
