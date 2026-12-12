package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Entidad JPA que representa el registro de realización técnica e incidencias
 * de una prueba diagnóstica (CU-MED-05).
 */
@Entity
@Table(
        name = "study_executions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_study_execution_appointment",
                        columnNames = "appointment_id"),
                @UniqueConstraint(
                        name = "uq_study_execution_dicom_uid",
                        columnNames = "dicom_study_uid")
        })
public class StudyExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "appointment_id", nullable = false)
    private Long appointmentId;

    @Column(name = "prescription_id", nullable = false)
    private Long prescriptionId;

    @Column(name = "dicom_study_uid", nullable = false, length = 128)
    private String dicomStudyUid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExecutionStatus status;

    @Column(name = "has_incidents", nullable = false)
    private boolean hasIncidents;

    @Column(name = "incident_description", length = 2000)
    private String incidentDescription;

    @Column(name = "technical_notes", length = 2000)
    private String technicalNotes;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @Column(name = "recorded_by", nullable = false, length = 100)
    private String recordedBy;

    protected StudyExecution() {
        // JPA
    }

    public StudyExecution(Long appointmentId,
                          Long prescriptionId,
                          String dicomStudyUid,
                          ExecutionStatus status,
                          boolean hasIncidents,
                          String incidentDescription,
                          String technicalNotes,
                          LocalDateTime executedAt,
                          String recordedBy) {
        this.appointmentId = appointmentId;
        this.prescriptionId = prescriptionId;
        this.dicomStudyUid = dicomStudyUid;
        this.status = status;
        this.hasIncidents = hasIncidents;
        this.incidentDescription = incidentDescription;
        this.technicalNotes = technicalNotes;
        this.executedAt = executedAt;
        this.recordedBy = recordedBy;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public String getDicomStudyUid() {
        return dicomStudyUid;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public boolean isHasIncidents() {
        return hasIncidents;
    }

    public String getIncidentDescription() {
        return incidentDescription;
    }

    public String getTechnicalNotes() {
        return technicalNotes;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public String getRecordedBy() {
        return recordedBy;
    }
}
