package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Contenedor inmutable de criterios de búsqueda multicriterio de pacientes (CU-ADM-10).
 */
public record PatientSearchCriteria(
        String dni,
        String sip,
        String name,
        String birthDate,
        Boolean active
) {
    public static PatientSearchCriteria empty() {
        return new PatientSearchCriteria(null, null, null, null, null);
    }
}
