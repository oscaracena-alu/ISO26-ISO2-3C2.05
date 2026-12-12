package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidad JPA de prescripción diagnóstica (CU-MED-01).
 */
@Entity
@Table(name = "prescriptions")
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "test_type_id", nullable = false)
    private Long testTypeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrescriptionPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PrescriptionStatus status;

    @Column(name = "clinical_data", nullable = false, length = 2000)
    private String clinicalData;

    @Column(name = "medical_justification", nullable = false, length = 2000)
    private String medicalJustification;

    @Column(length = 1000)
    private String observations;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Prescription() {
        // JPA
    }

    public Prescription(Long patientId,
                        Long doctorId,
                        Long testTypeId,
                        PrescriptionPriority priority,
                        String clinicalData,
                        String medicalJustification,
                        String observations) {
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.testTypeId = testTypeId;
        this.priority = priority;
        this.status = PrescriptionStatus.PENDING_APPOINTMENT;
        this.clinicalData = clinicalData;
        this.medicalJustification = medicalJustification;
        this.observations = observations;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = PrescriptionStatus.PENDING_APPOINTMENT;
        }
    }

    /**
     * Marca la prescripción como citada tras asignarle una cita (CU-ADM-04).
     */
    public void markAsScheduled() {
        this.status = PrescriptionStatus.SCHEDULED;
    }

    /**
     * Marca la prescripción como completada tras registrar la realización de la prueba (CU-MED-05).
     */
    public void markAsCompleted() {
        this.status = PrescriptionStatus.COMPLETED;
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public Long getDoctorId() { return doctorId; }
    public Long getTestTypeId() { return testTypeId; }
    public PrescriptionPriority getPriority() { return priority; }
    public PrescriptionStatus getStatus() { return status; }
    public String getClinicalData() { return clinicalData; }
    public String getMedicalJustification() { return medicalJustification; }
    public String getObservations() { return observations; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
