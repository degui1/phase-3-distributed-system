package br.com.fiap.hospital.appointment.infra.database.entity;

import br.com.fiap.hospital.appointment.domain.entity.Appointment.Status;
import jakarta.persistence.*;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "appointment")
public class AppointmentJpaEntity implements Persistable<UUID> {
    @Id
    private UUID id;

    @Column(name = "doctor_id", nullable = false)
    private long doctorId;

    @Column(name = "patient_id", nullable = false)
    private long patientId;

    @Column(name = "nurse_id")
    private Long nurseId;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "previous_id", unique = true)
    private UUID previousId;

    private Short reserved;

    // The domain assigns the UUID before insertion. A new row must never merge into an existing one.
    @Transient
    private boolean newEntity = true;

    protected AppointmentJpaEntity() {}

    public AppointmentJpaEntity(UUID id, long doctorId, long patientId, Long nurseId,
                                Instant startsAt, Status status, UUID previousId) {
        this.id = id;
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.nurseId = nurseId;
        this.startsAt = startsAt;
        this.status = status;
        this.previousId = previousId;
        this.reserved = reservationFor(status);
    }

    public static Short reservationFor(Status status) {
        return switch (status) {
            case CANCELLED, RESCHEDULED -> null;
            default -> (short) 1;
        };
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        newEntity = false;
    }

    @Override
    public boolean isNew() { return newEntity; }

    @Override
    public UUID getId() { return id; }
    public long getDoctorId() { return doctorId; }
    public long getPatientId() { return patientId; }
    public Long getNurseId() { return nurseId; }
    public Instant getStartsAt() { return startsAt; }
    public Status getStatus() { return status; }
    public UUID getPreviousId() { return previousId; }
}
