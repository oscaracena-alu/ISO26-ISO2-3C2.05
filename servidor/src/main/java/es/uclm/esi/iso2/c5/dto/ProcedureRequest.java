
package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO that encapsulates the data sent by the client
 * when creating or updating a diagnostic procedure.
 */
public class ProcedureRequest {

    @NotBlank(message = "El nombre de la prueba es requerido")
    private String name;

    @NotBlank(message = "El tipo de la prueba es requerido")
    private String type;

    @NotNull(message = "La duración estimada de la prueba es requerida")
    @Positive(message = "La duración estimada de la prueba debe ser positiva")
    private Integer estimatedDuration;

    private String priorPreparation;

    private boolean requiresContrast;

    private boolean requiresConsent;

    private boolean active = true;

    public ProcedureRequest() {
    }

    public ProcedureRequest(String name, String type, Integer estimatedDuration,
                            String priorPreparation, boolean requiresContrast,
                            boolean requiresConsent, boolean active) {
        this.name = name;
        this.type = type;
        this.estimatedDuration = estimatedDuration;
        this.priorPreparation = priorPreparation;
        this.requiresContrast = requiresContrast;
        this.requiresConsent = requiresConsent;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getEstimatedDuration() {
        return estimatedDuration;
    }

    public void setEstimatedDuration(Integer estimatedDuration) {
        this.estimatedDuration = estimatedDuration;
    }

    public String getPriorPreparation() {
        return priorPreparation;
    }

    public void setPriorPreparation(String priorPreparation) {
        this.priorPreparation = priorPreparation;
    }

    public boolean isRequiresContrast() {
        return requiresContrast;
    }

    public void setRequiresContrast(boolean requiresContrast) {
        this.requiresContrast = requiresContrast;
    }

    public boolean isRequiresConsent() {
        return requiresConsent;
    }

    public void setRequiresConsent(boolean requiresConsent) {
        this.requiresConsent = requiresConsent;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}