package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * DTO de entrada para registrar la realización técnica de una prueba e incidencias (CU-MED-05, D-028).
 */
public class StudyExecutionRequestDTO {

    @NotNull(message = "La fecha y hora de ejecución es obligatoria")
    private LocalDateTime executedAt;

    @NotNull(message = "Debe indicar si se produjeron incidencias")
    private Boolean hasIncidents;

    @Size(max = 2000, message = "La descripción de la incidencia no puede superar los 2000 caracteres")
    private String incidentDescription;

    @Size(max = 2000, message = "Las notas técnicas no pueden superar los 2000 caracteres")
    private String technicalNotes;

    @NotBlank(message = "El identificador DICOM del estudio es obligatorio")
    @Size(max = 128, message = "El identificador DICOM no puede superar los 128 caracteres")
    private String dicomStudyUid;

    public StudyExecutionRequestDTO() {
    }

    public StudyExecutionRequestDTO(LocalDateTime executedAt,
                                    Boolean hasIncidents,
                                    String incidentDescription,
                                    String technicalNotes,
                                    String dicomStudyUid) {
        this.executedAt = executedAt;
        this.hasIncidents = hasIncidents;
        this.incidentDescription = incidentDescription;
        this.technicalNotes = technicalNotes;
        this.dicomStudyUid = dicomStudyUid;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(LocalDateTime executedAt) {
        this.executedAt = executedAt;
    }

    public Boolean getHasIncidents() {
        return hasIncidents;
    }

    public void setHasIncidents(Boolean hasIncidents) {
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

    public String getDicomStudyUid() {
        return dicomStudyUid;
    }

    public void setDicomStudyUid(String dicomStudyUid) {
        this.dicomStudyUid = dicomStudyUid;
    }
}
