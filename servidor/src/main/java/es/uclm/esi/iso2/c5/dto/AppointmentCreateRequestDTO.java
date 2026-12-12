package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * DTO de entrada para asignar una cita a una prescripción pendiente (CU-ADM-04).
 */
public class AppointmentCreateRequestDTO {

    @NotNull(message = "El identificador de prescripción es obligatorio")
    @Positive(message = "El identificador de prescripción debe ser positivo")
    private Long prescriptionId;

    @NotNull(message = "El identificador de sala es obligatorio")
    @Positive(message = "El identificador de sala debe ser positivo")
    private Long roomId;

    @NotNull(message = "La fecha y hora de inicio son obligatorias")
    @Future(message = "La fecha y hora de inicio deben ser futuras")
    private LocalDateTime scheduledStart;

    @Size(max = 500, message = "Las notas no pueden superar los 500 caracteres")
    private String notes;

    public AppointmentCreateRequestDTO() {
    }

    public AppointmentCreateRequestDTO(Long prescriptionId,
                                       Long roomId,
                                       LocalDateTime scheduledStart,
                                       String notes) {
        this.prescriptionId = prescriptionId;
        this.roomId = roomId;
        this.scheduledStart = scheduledStart;
        this.notes = notes;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(Long prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public void setScheduledStart(LocalDateTime scheduledStart) {
        this.scheduledStart = scheduledStart;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
