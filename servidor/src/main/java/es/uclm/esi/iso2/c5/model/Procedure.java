package es.uclm.esi.iso2.c5.model;

import jakarta.persistence.*;

@Entity
@Table(
    name = "procedures",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"name", "type"})
    }
)

public class Procedure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private Integer estimatedDuration; // In minutes

    @Column(length = 500)
    private String priorPreparation;

    @Column(nullable = false)
    private boolean requiresContrast;

    @Column(nullable = false)
    private boolean requiresConsent;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, length = 100)
    private String type;

    public Procedure() {
    }

    public Procedure(String name, String type, Integer estimatedDuration,
                     String priorPreparation, boolean requiresContrast,
                     boolean requiresConsent) {
        this.name = name;
        this.type = type;
        this.estimatedDuration = estimatedDuration;
        this.priorPreparation = priorPreparation;
        this.requiresContrast = requiresContrast;
        this.requiresConsent = requiresConsent;
        this.active = true;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isActive() {
        return active;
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


}
