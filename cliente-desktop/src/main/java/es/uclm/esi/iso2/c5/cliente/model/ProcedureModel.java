package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Modelo de datos inmutable que representa un tipo de prueba del catálogo
 * (CU-SYS-02).
 *
 * <p>Se corresponde campo a campo con el {@code ProcedureResponse} del
 * servidor. Los campos de texto nunca son {@code null} para simplificar la
 * presentación en la tabla y en el formulario.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProcedureModel(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("type") String type,
        @JsonProperty("estimatedDuration") Integer estimatedDuration,
        @JsonProperty("priorPreparation") String priorPreparation,
        @JsonProperty("requiresContrast") boolean requiresContrast,
        @JsonProperty("requiresConsent") boolean requiresConsent,
        @JsonProperty("active") boolean active) {

    public ProcedureModel {
        name = name == null ? "" : name;
        type = type == null ? "" : type;
        priorPreparation = priorPreparation == null ? "" : priorPreparation;
    }

    /**
     * Modalidad lista para mostrar en la tabla.
     */
    public String modalityDisplayName() {
        return type.isBlank() ? "—" : type;
    }

    /**
     * Duración estimada lista para mostrar en la tabla.
     */
    public String durationDisplayName() {
        return estimatedDuration == null ? "—" : estimatedDuration + " min";
    }

    /**
     * Preparación previa lista para mostrar en la tabla.
     */
    public String priorPreparationDisplayName() {
        return priorPreparation.isBlank() ? "—" : priorPreparation;
    }
}
