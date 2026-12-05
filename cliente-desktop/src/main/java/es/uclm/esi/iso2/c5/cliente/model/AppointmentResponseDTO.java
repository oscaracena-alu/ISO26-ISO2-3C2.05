package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Respuesta del endpoint de asignación de cita (CU-ADM-04).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AppointmentResponseDTO(
        @JsonProperty("id") Long id,
        @JsonProperty("prescriptionId") Long prescriptionId,
        @JsonProperty("patientId") Long patientId,
        @JsonProperty("roomId") Long roomId,
        @JsonProperty("scheduledStart") String scheduledStart,
        @JsonProperty("scheduledEnd") String scheduledEnd,
        @JsonProperty("status") String status,
        @JsonProperty("notes") String notes,
        @JsonProperty("createdAt") String createdAt,
        @JsonProperty("assignedBy") String assignedBy) {

    public AppointmentResponseDTO {
        scheduledStart = scheduledStart == null ? "" : scheduledStart;
        scheduledEnd = scheduledEnd == null ? "" : scheduledEnd;
        status = status == null ? "" : status;
        notes = notes == null ? "" : notes;
        createdAt = createdAt == null ? "" : createdAt;
        assignedBy = assignedBy == null ? "" : assignedBy;
    }
}
