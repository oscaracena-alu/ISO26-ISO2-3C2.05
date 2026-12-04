package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Respuesta del endpoint de creación de prescripción (CU-MED-01).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PrescriptionResponseDTO(
        @JsonProperty("id") Long id,
        @JsonProperty("patientId") Long patientId,
        @JsonProperty("doctorId") Long doctorId,
        @JsonProperty("testTypeId") Long testTypeId,
        @JsonProperty("priority") String priority,
        @JsonProperty("status") String status,
        @JsonProperty("clinicalData") String clinicalData,
        @JsonProperty("medicalJustification") String medicalJustification,
        @JsonProperty("observations") String observations,
        @JsonProperty("createdAt") String createdAt) {

    public PrescriptionResponseDTO {
        priority = priority == null ? "" : priority;
        status = status == null ? "" : status;
        clinicalData = clinicalData == null ? "" : clinicalData;
        medicalJustification = medicalJustification == null ? "" : medicalJustification;
        observations = observations == null ? "" : observations;
        createdAt = createdAt == null ? "" : createdAt;
    }
}
