package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Cuerpo de la petición de actualización de un tipo de prueba
 * ({@code PUT /api/v1/procedures/{id}}).
 *
 * <p>Incluye el estado {@code active} porque la baja lógica se realiza con la
 * misma operación de actualización (D-035), sin borrar el registro.</p>
 */
public record ProcedureUpdateRequest(
        @JsonProperty("name") String name,
        @JsonProperty("type") String type,
        @JsonProperty("estimatedDuration") Integer estimatedDuration,
        @JsonProperty("priorPreparation") String priorPreparation,
        @JsonProperty("requiresContrast") boolean requiresContrast,
        @JsonProperty("requiresConsent") boolean requiresConsent,
        @JsonProperty("active") boolean active) {

    /**
     * Construye la actualización a partir de un registro existente.
     */
    public static ProcedureUpdateRequest from(ProcedureModel procedure) {
        Objects.requireNonNull(procedure, "procedure");
        return new ProcedureUpdateRequest(
                procedure.name(),
                procedure.type(),
                procedure.estimatedDuration(),
                procedure.priorPreparation(),
                procedure.requiresContrast(),
                procedure.requiresConsent(),
                procedure.active());
    }

    /**
     * Construye la baja lógica: conserva todos los datos y marca el registro
     * como inactivo.
     */
    public static ProcedureUpdateRequest deactivate(ProcedureModel procedure) {
        Objects.requireNonNull(procedure, "procedure");
        return new ProcedureUpdateRequest(
                procedure.name(),
                procedure.type(),
                procedure.estimatedDuration(),
                procedure.priorPreparation(),
                procedure.requiresContrast(),
                procedure.requiresConsent(),
                false);
    }
}
