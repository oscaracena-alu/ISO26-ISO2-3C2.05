package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para crear una prescripción diagnóstica (CU-MED-01).
 */
public class PrescriptionCreateRequestDTO {

    @NotNull(message = "El identificador de paciente es obligatorio")
    @Positive(message = "El identificador de paciente debe ser positivo")
    private Long patientId;

    @NotNull(message = "El identificador de tipo de prueba es obligatorio")
    @Positive(message = "El identificador de tipo de prueba debe ser positivo")
    private Long testTypeId;

    @NotNull(message = "La prioridad es obligatoria")
    private PrescriptionPriority priority;

    @NotBlank(message = "Los datos clínicos son obligatorios")
    @Size(min = 10, max = 2000, message = "Los datos clínicos deben tener entre 10 y 2000 caracteres")
    private String clinicalData;

    @NotBlank(message = "La justificación médica es obligatoria")
    @Size(min = 10, max = 2000, message = "La justificación médica debe tener entre 10 y 2000 caracteres")
    private String medicalJustification;

    @Size(max = 1000, message = "Las observaciones no pueden superar los 1000 caracteres")
    private String observations;

    public PrescriptionCreateRequestDTO() {
    }

    public PrescriptionCreateRequestDTO(Long patientId,
                                        Long testTypeId,
                                        PrescriptionPriority priority,
                                        String clinicalData,
                                        String medicalJustification,
                                        String observations) {
        this.patientId = patientId;
        this.testTypeId = testTypeId;
        this.priority = priority;
        this.clinicalData = clinicalData;
        this.medicalJustification = medicalJustification;
        this.observations = observations;
    }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public Long getTestTypeId() { return testTypeId; }
    public void setTestTypeId(Long testTypeId) { this.testTypeId = testTypeId; }
    public PrescriptionPriority getPriority() { return priority; }
    public void setPriority(PrescriptionPriority priority) { this.priority = priority; }
    public String getClinicalData() { return clinicalData; }
    public void setClinicalData(String clinicalData) { this.clinicalData = clinicalData; }
    public String getMedicalJustification() { return medicalJustification; }
    public void setMedicalJustification(String medicalJustification) { this.medicalJustification = medicalJustification; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
}
