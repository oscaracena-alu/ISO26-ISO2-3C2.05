package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Datos de alta de un paciente (CU-ADM-01).
 *
 * Es a la vez el formulario que entrega la vista al controlador y el cuerpo JSON
 * de {@code POST /api/v1/patients} ({@code CreatePatientRequest} del servidor).
 * Todos los campos son texto para no depender de módulos adicionales de Jackson:
 * {@code birthDate} viaja como fecha ISO-8601 {@code AAAA-MM-DD}. Los campos
 * opcionales sin valor son {@code null} y no se serializan.
 *
 * Las constantes {@code FIELD_*} coinciden con los nombres JSON y se usan como
 * claves de los mensajes de error por campo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CreatePatientRequest(
        String dni,
        String sip,
        String firstName,
        String lastName,
        String birthDate,
        String gender,
        String phone,
        String email,
        String address) {

    public static final String FIELD_DNI = "dni";
    public static final String FIELD_SIP = "sip";
    public static final String FIELD_FIRST_NAME = "firstName";
    public static final String FIELD_LAST_NAME = "lastName";
    public static final String FIELD_BIRTH_DATE = "birthDate";
    public static final String FIELD_GENDER = "gender";
    public static final String FIELD_PHONE = "phone";
    public static final String FIELD_EMAIL = "email";
    public static final String FIELD_ADDRESS = "address";
}
