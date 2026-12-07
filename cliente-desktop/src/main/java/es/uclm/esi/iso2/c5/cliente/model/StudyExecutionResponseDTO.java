package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO de respuesta del servidor tras registrar la realización de una prueba (CU-MED-05).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StudyExecutionResponseDTO(
        Long id,
        Long appointmentId,
        Long prescriptionId,
        String dicomStudyUid,
        String status,
        boolean hasIncidents,
        String incidentDescription,
        String technicalNotes,
        String executedAt,
        String recordedBy
) {
}
