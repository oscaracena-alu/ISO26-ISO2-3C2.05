package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Datos capturados por la vista Swing de prescripción (CU-MED-01).
 * Los identificadores viajan como texto para que el controlador pueda validar
 * formato y límites antes de convertirlos al DTO REST.
 */
public record PrescriptionFormInput(
        String patientId,
        String testTypeId,
        String priority,
        String clinicalData,
        String medicalJustification,
        String observations) {
}
