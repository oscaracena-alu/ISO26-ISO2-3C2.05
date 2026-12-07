package es.uclm.esi.iso2.c5.cliente.model;

/**
 * DTO de petición para registrar la realización técnica de una prueba e incidencias (CU-MED-05).
 */
public record StudyExecutionRequestDTO(
        String executedAt,
        boolean hasIncidents,
        String incidentDescription,
        String technicalNotes,
        String dicomStudyUid
) {
}
