package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cuerpo de la petición de alta de un tipo de prueba
 * ({@code POST /api/v1/procedures}).
 *
 * <p>Es un DTO independiente del de actualización para que el alta no pueda
 * enviar por error el estado de un registro existente.</p>
 */
public record ProcedureCreateRequest(
        @JsonProperty("name") String name,
        @JsonProperty("type") String type,
        @JsonProperty("estimatedDuration") Integer estimatedDuration,
        @JsonProperty("priorPreparation") String priorPreparation,
        @JsonProperty("requiresContrast") boolean requiresContrast,
        @JsonProperty("requiresConsent") boolean requiresConsent,
        @JsonProperty("active") boolean active) {

    /**
     * Alta de un tipo de prueba activo (valor por defecto del servidor).
     */
    public ProcedureCreateRequest(String name,
                                  String type,
                                  Integer estimatedDuration,
                                  String priorPreparation,
                                  boolean requiresContrast,
                                  boolean requiresConsent) {
        this(name, type, estimatedDuration, priorPreparation,
                requiresContrast, requiresConsent, true);
    }
}
