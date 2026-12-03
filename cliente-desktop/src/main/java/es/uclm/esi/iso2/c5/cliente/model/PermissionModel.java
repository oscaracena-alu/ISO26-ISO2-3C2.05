package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/**
 * Modelo de datos inmutable que representa un permiso del sistema RBAC.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PermissionModel(
        @JsonProperty("id") Long id,
        @JsonProperty("key") String key,
        @JsonProperty("name") String name,
        @JsonProperty("module") String module) {

    public PermissionModel {
        // En peticiones/respuestas pueden llegar nulos temporalmente durante el mapeo
    }

    public String displayName() {
        return name != null && !name.isBlank() ? name : (key != null ? key : "Permiso #" + id);
    }
}
