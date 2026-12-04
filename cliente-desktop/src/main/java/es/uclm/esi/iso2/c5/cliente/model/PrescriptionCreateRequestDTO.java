package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cuerpo de la petición de creación de prescripción (CU-MED-01).
 * Se corresponde con el contrato REST {@code POST /api/v1/prescriptions}.
 */
public record PrescriptionCreateRequestDTO(
        @JsonProperty("patientId") Long patientId,
        @JsonProperty("testTypeId") Long testTypeId,
        @JsonProperty("priority") String priority,
        @JsonProperty("clinicalData") String clinicalData,
        @JsonProperty("medicalJustification") String medicalJustification,
        @JsonProperty("observations") String observations) {
}
