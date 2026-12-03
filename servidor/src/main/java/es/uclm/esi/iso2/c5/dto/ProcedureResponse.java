
package es.uclm.esi.iso2.c5.dto;

/**
 * DTO returned by the server containing the information
 * of a diagnostic procedure.
 */
public class ProcedureResponse {

    private Long id;
    private String name;
    private String type;
    private Integer estimatedDuration;
    private String priorPreparation;
    private boolean requiresContrast;
    private boolean requiresConsent;
    private boolean active;

    public ProcedureResponse() {
    }

    public ProcedureResponse(Long id, String name, String type, Integer estimatedDuration, String priorPreparation,
                            boolean requiresContrast, boolean requiresConsent, boolean active) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.estimatedDuration = estimatedDuration;
        this.priorPreparation = priorPreparation;
        this.requiresContrast = requiresContrast;
        this.requiresConsent = requiresConsent;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
