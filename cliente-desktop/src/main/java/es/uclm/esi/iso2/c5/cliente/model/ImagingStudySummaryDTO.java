package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resumen de un estudio de imagen con su informe asociado (CU-MED-07).
 *
 * Refleja el contrato de {@code GET /api/v1/patients/{patientId}/imaging-studies}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ImagingStudySummaryDTO(
        String studyUid,
        Long appointmentId,
        Long prescriptionId,
        String testTypeName,
        String studyDate,
        Long reportId,
        String reportStatus,
        String reportSummary,
        Integer dicomImageCount
) {
}
