package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePatientRequest(
        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(max = 50, message = "El nombre de usuario no puede superar 50 caracteres")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
        String password,

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 100, message = "El nombre completo no puede superar 100 caracteres")
        String fullName,

        @NotBlank(message = "El DNI o SIP es obligatorio")
        @Size(max = 20, message = "El DNI o SIP no puede superar 20 caracteres")
        String dniOrSip,

        @Size(max = 20, message = "El teléfono no puede superar 20 caracteres")
        String phone
) {
}