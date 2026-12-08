package es.uclm.esi.iso2.c5.cliente.model;

public record AppointmentRescheduleRequest(
        Long newRoomId,
        String newScheduledStart,
        String reason
) {
}