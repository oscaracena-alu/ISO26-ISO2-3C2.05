package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Criterios de búsqueda del catálogo de tipos de prueba (D-037).
 *
 * <p>Agrupa los tres filtros de la vista en un único valor inmutable para no
 * arrastrar parámetros sueltos por el controlador y la tabla.</p>
 */
public record ProcedureFilter(String name, String modality, Boolean active) {

    public ProcedureFilter {
        name = name == null ? "" : name.trim();
        modality = modality == null ? "" : modality.trim();
    }

    public static ProcedureFilter empty() {
        return new ProcedureFilter("", "", null);
    }

    public boolean hasName() {
        return !name.isBlank();
    }

    public boolean hasModality() {
        return !modality.isBlank();
    }

    public boolean hasActive() {
        return active != null;
    }
}
