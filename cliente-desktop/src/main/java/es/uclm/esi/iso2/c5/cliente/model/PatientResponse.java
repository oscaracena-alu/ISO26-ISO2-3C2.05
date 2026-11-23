package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Paciente creado, tal y como lo devuelve el servidor con HTTP 201
 * ({@code PatientResponse}). El identificador y las fechas se reciben como
 * texto (ISO-8601 en las fechas) para tolerar cualquier tipo de id.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PatientResponse(
        String id,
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
        String createdAt) {
}
