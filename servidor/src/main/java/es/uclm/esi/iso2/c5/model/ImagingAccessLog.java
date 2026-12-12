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

import java.time.LocalDateTime;

/**
 * Registro inmutable de cada consulta autorizada a informes e imágenes DICOM (CU-MED-07).
 *
 * <p>Da cumplimiento al requisito de trazabilidad y auditoría de datos clínicos
 * ({@code RNF-06}). El {@code study_uid} es nulo en las consultas de listado y
 * obligatorio en las consultas de detalle.</p>
 */
@Entity
@Table(
        name = "imaging_access_logs",
        indexes = {
                @Index(
                        name = "idx_imaging_access_patient_date",
                        columnList = "patient_id, accessed_at"),
                @Index(
                        name = "idx_imaging_access_study",
                        columnList = "study_uid")
        })
public class ImagingAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "study_uid", length = 128)
    private String studyUid;

    @Column(name = "doctor_username", nullable = false, length = 100)
    private String doctorUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 30)
    private ImagingAccessAction actionType;

    @Column(name = "accessed_at", nullable = false, updatable = false)
    private LocalDateTime accessedAt;

    protected ImagingAccessLog() {
        // JPA
    }

    public ImagingAccessLog(Long patientId,
                            String studyUid,
                            String doctorUsername,
                            ImagingAccessAction actionType) {
        this.patientId = patientId;
        this.studyUid = studyUid;
        this.doctorUsername = doctorUsername;
        this.actionType = actionType;
    }

    @PrePersist
    protected void onCreate() {
        if (this.accessedAt == null) {
            this.accessedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public String getStudyUid() {
        return studyUid;
    }

    public String getDoctorUsername() {
        return doctorUsername;
    }

    public ImagingAccessAction getActionType() {
        return actionType;
    }

    public LocalDateTime getAccessedAt() {
        return accessedAt;
    }
}
