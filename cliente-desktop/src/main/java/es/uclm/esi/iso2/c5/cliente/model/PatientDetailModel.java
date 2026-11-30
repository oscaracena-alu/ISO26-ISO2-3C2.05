package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Modelo inmutable con la ficha completa de un paciente (CU-ADM-10).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PatientDetailModel(
        Long id,
        String dni,
        String sip,
        String firstName,
        String lastName,
        String birthDate,
        String gender,
        String phone,
        String email,
        String address,
        boolean active,
        String createdAt,
        String updatedAt
) {
}
