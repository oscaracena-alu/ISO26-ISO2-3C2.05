package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Modelo inmutable de resumen de paciente para listados y tablas (CU-ADM-10).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PatientSummaryModel(
        Long id,
        String dni,
        String sip,
        String firstName,
        String lastName,
        String birthDate,
        String gender,
        String phone,
        boolean active
) {
}
