package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Datos capturados en el formulario de realización de prueba e incidencias (CU-MED-05).
 */
public record StudyExecutionFormInput(
        String appointmentId,
        String executedAt,
        boolean hasIncidents,
        String incidentDescription,
        String technicalNotes,
        String dicomStudyUid
) {
}
