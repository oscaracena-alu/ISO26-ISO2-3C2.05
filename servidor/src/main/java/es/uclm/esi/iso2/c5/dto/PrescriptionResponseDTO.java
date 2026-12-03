package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;

import java.time.LocalDateTime;

/**
 * DTO de salida para una prescripción diagnóstica (CU-MED-01).
 */
public class PrescriptionResponseDTO {

    private Long id;
    private Long patientId;
    private Long doctorId;
    private Long testTypeId;
    private PrescriptionPriority priority;
    private PrescriptionStatus status;
    private String clinicalData;
    private String medicalJustification;
    private String observations;
    private LocalDateTime createdAt;

    public PrescriptionResponseDTO() {
    }

    public PrescriptionResponseDTO(Long id,
                                   Long patientId,
                                   Long doctorId,
                                   Long testTypeId,
                                   PrescriptionPriority priority,
                                   PrescriptionStatus status,
                                   String clinicalData,
                                   String medicalJustification,
                                   String observations,
                                   LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.testTypeId = testTypeId;
        this.priority = priority;
        this.status = status;
        this.clinicalData = clinicalData;
        this.medicalJustification = medicalJustification;
        this.observations = observations;
        this.createdAt = createdAt;
    }

    public static PrescriptionResponseDTO from(Prescription prescription) {
        return new PrescriptionResponseDTO(
                prescription.getId(),
                prescription.getPatientId(),
                prescription.getDoctorId(),
                prescription.getTestTypeId(),
                prescription.getPriority(),
                prescription.getStatus(),
                prescription.getClinicalData(),
                prescription.getMedicalJustification(),
                prescription.getObservations(),
                prescription.getCreatedAt());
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
