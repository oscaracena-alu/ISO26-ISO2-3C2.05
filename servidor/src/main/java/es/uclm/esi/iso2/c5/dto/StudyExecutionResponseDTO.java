package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.ExecutionStatus;

import java.time.LocalDateTime;

/**
 * DTO de salida con el resultado del registro de realización de una prueba diagnóstica (CU-MED-05, D-028).
 */
public class StudyExecutionResponseDTO {

    private Long id;
    private Long appointmentId;
    private Long prescriptionId;
    private String dicomStudyUid;
    private ExecutionStatus status;
    private boolean hasIncidents;
    private String incidentDescription;
    private String technicalNotes;
    private LocalDateTime executedAt;
    private String recordedBy;

    public StudyExecutionResponseDTO() {
    }

    public StudyExecutionResponseDTO(Long id,
                                     Long appointmentId,
                                     Long prescriptionId,
                                     String dicomStudyUid,
                                     ExecutionStatus status,
                                     boolean hasIncidents,
                                     String incidentDescription,
                                     String technicalNotes,
                                     LocalDateTime executedAt,
                                     String recordedBy) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.prescriptionId = prescriptionId;
        this.dicomStudyUid = dicomStudyUid;
        this.status = status;
        this.hasIncidents = hasIncidents;
        this.incidentDescription = incidentDescription;
        this.technicalNotes = technicalNotes;
        this.executedAt = executedAt;
        this.recordedBy = recordedBy;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(Long prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public String getDicomStudyUid() {
        return dicomStudyUid;
    }

    public void setDicomStudyUid(String dicomStudyUid) {
        this.dicomStudyUid = dicomStudyUid;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public void setStatus(ExecutionStatus status) {
        this.status = status;
    }

    public boolean isHasIncidents() {
        return hasIncidents;
    }

    public void setHasIncidents(boolean hasIncidents) {
        this.hasIncidents = hasIncidents;
    }

    public String getIncidentDescription() {
        return incidentDescription;
    }

    public void setIncidentDescription(String incidentDescription) {
        this.incidentDescription = incidentDescription;
    }

    public String getTechnicalNotes() {
        return technicalNotes;
    }

    public void setTechnicalNotes(String technicalNotes) {
        this.technicalNotes = technicalNotes;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(LocalDateTime executedAt) {
        this.executedAt = executedAt;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(String recordedBy) {
        this.recordedBy = recordedBy;
    }
}
