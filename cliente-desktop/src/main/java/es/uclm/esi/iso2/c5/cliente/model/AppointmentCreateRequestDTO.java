package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cuerpo de la petición de asignación de cita (CU-ADM-04).
 * Se corresponde con el contrato REST {@code POST /api/v1/appointments}.
 *
 * {@code scheduledStart} se envía como texto ISO local
 * ({@code yyyy-MM-ddTHH:mm:ss}) para no depender del módulo JSR-310 de Jackson.
 */
public record AppointmentCreateRequestDTO(
        @JsonProperty("prescriptionId") Long prescriptionId,
        @JsonProperty("roomId") Long roomId,
        @JsonProperty("scheduledStart") String scheduledStart,
        @JsonProperty("notes") String notes) {
}
