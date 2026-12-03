package es.uclm.esi.iso2.c5.cliente.net;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Error controlado del alta de pacientes (CU-ADM-01).
 *
 * El {@link Kind} permite al controlador decidir el mensaje de interfaz sin
 * acoplarse a códigos HTTP concretos. En los errores de validación del servidor
 * incluye además los mensajes por campo.
 */
public class PatientApiException extends Exception {

    public enum Kind {
        /** HTTP 400: datos inválidos (con mensajes por campo si el servidor los envía). */
        VALIDATION_ERROR,
        /** HTTP 409: ya existe un paciente con ese DNI o SIP. */
        DUPLICATE_PATIENT,
        /** HTTP 401: token ausente, inválido o caducado. */
        UNAUTHORIZED,
        /** HTTP 403: el rol del usuario no puede realizar la operación. */
        FORBIDDEN,
        /** HTTP 404: paciente no encontrado. */
        NOT_FOUND,
        /** HTTP 5xx: error interno del servidor. */
        SERVER_ERROR,
        /** Fallo de red, DNS, timeout o conexión rechazada. */
        CONNECTIVITY_ERROR,
        /** Respuesta no esperada o contrato incumplido. */
        UNEXPECTED_RESPONSE
    }

    private final Kind kind;
    private final int httpStatus;
    private final Map<String, String> fieldErrors;

    public PatientApiException(Kind kind, String message) {
        this(kind, -1, message, Map.of(), null);
    }

    public PatientApiException(Kind kind, String message, Throwable cause) {
        this(kind, -1, message, Map.of(), cause);
    }

    public PatientApiException(Kind kind, int httpStatus, String message) {
        this(kind, httpStatus, message, Map.of(), null);
    }

    public PatientApiException(Kind kind, int httpStatus, String message,
                               Map<String, String> fieldErrors) {
        this(kind, httpStatus, message, fieldErrors, null);
    }

    public PatientApiException(Kind kind, int httpStatus, String message,
                               Map<String, String> fieldErrors, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.httpStatus = httpStatus;
        this.fieldErrors = fieldErrors == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Kind getKind() {
        return kind;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    /** Mensajes de validación por nombre de campo; vacío si no hay detalle. */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
