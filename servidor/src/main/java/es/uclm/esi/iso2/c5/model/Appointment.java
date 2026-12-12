package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Entidad JPA que representa una cita diagnóstica asignada a una prescripción (CU-ADM-04).
 *
 * <p>La restricción {@code UNIQUE (prescription_id)} actúa como última línea de defensa
 * contra la doble asignación de una misma prescripción.</p>
 */
@Entity
@Table(
        name = "appointments",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_appointment_prescription",
                columnNames = "prescription_id"),
        indexes = @Index(
                name = "idx_appointment_room_start",
                columnList = "room_id, scheduled_start"))
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "prescription_id", nullable = false)
    private Long prescriptionId;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "scheduled_start", nullable = false)
    private LocalDateTime scheduledStart;

    @Column(name = "scheduled_end", nullable = false)
    private LocalDateTime scheduledEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AppointmentStatus status;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "assigned_by", nullable = false, length = 100)
    private String assignedBy;

    protected Appointment() {
        // JPA
    }

    public Appointment(Long prescriptionId,
                       Long patientId,
                       Long roomId,
                       LocalDateTime scheduledStart,
                       LocalDateTime scheduledEnd,
                       String notes,
                       String assignedBy) {
        this.prescriptionId = prescriptionId;
        this.patientId = patientId;
        this.roomId = roomId;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.status = AppointmentStatus.SCHEDULED;
        this.notes = notes;
        this.assignedBy = assignedBy;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = AppointmentStatus.SCHEDULED;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getAssignedBy() {
        return assignedBy;
    }
}
