package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Datos capturados por la vista Swing de asignación de citas (CU-ADM-04).
 *
 * Los identificadores y la fecha viajan como texto para que el controlador
 * pueda validar formato y límites antes de convertirlos al DTO REST.
 */
public record AppointmentFormInput(
        String prescriptionId,
        String roomId,
        String scheduledStart,
        String notes) {
}
