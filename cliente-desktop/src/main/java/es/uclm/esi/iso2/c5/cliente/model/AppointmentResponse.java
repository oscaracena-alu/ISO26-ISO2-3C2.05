package es.uclm.esi.iso2.c5.cliente.model;

import java.time.Instant;
import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long prescriptionId,
        Long patientId,
        Long roomId,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        String status,
        String notes,
        Instant createdAt,
        String assignedBy
) {
}