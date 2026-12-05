package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;

import java.time.LocalDateTime;

/**
 * DTO de salida con los datos de una cita diagnóstica (CU-ADM-04).
 */
public class AppointmentResponseDTO {

    private Long id;
    private Long prescriptionId;
    private Long patientId;
    private Long roomId;
    private LocalDateTime scheduledStart;
    private LocalDateTime scheduledEnd;
    private AppointmentStatus status;
    private String notes;
    private LocalDateTime createdAt;
    private String assignedBy;

    public AppointmentResponseDTO() {
    }

    public AppointmentResponseDTO(Long id,
                                  Long prescriptionId,
                                  Long patientId,
                                  Long roomId,
                                  LocalDateTime scheduledStart,
                                  LocalDateTime scheduledEnd,
                                  AppointmentStatus status,
                                  String notes,
                                  LocalDateTime createdAt,
                                  String assignedBy) {
        this.id = id;
        this.prescriptionId = prescriptionId;
        this.patientId = patientId;
        this.roomId = roomId;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.status = status;
        this.notes = notes;
        this.createdAt = createdAt;
        this.assignedBy = assignedBy;
    }

    public static AppointmentResponseDTO from(Appointment appointment) {
        return new AppointmentResponseDTO(
                appointment.getId(),
                appointment.getPrescriptionId(),
                appointment.getPatientId(),
                appointment.getRoomId(),
                appointment.getScheduledStart(),
                appointment.getScheduledEnd(),
                appointment.getStatus(),
                appointment.getNotes(),
                appointment.getCreatedAt(),
                appointment.getAssignedBy());
    }

    public Long getId() {
        return id;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getAssignedBy() {
        return assignedBy;
    }
}
