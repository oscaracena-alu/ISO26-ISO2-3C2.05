package es.uclm.esi.iso2.c5.cliente.net;

import java.util.Objects;

/**
 * Excepción lanzada ante fallos HTTP o de red al registrar la realización de pruebas (CU-MED-05, D-032).
 */
public class StudyExecutionApiException extends Exception {

    public enum Kind {
        VALIDATION_ERROR,
        UNAUTHORIZED,
        FORBIDDEN,
        NOT_FOUND,
        CONFLICT,
        SERVER_ERROR,
        CONNECTIVITY_ERROR,
        UNEXPECTED_RESPONSE
    }

    private final Kind kind;
    private final int statusCode;
    private final String serverMessage;

    public StudyExecutionApiException(Kind kind, String message) {
        this(kind, 0, message, null, null);
    }

    public StudyExecutionApiException(Kind kind, String message, Throwable cause) {
        this(kind, 0, message, null, cause);
    }

    public StudyExecutionApiException(Kind kind, int statusCode, String serverMessage) {
        this(kind, statusCode, buildMessage(kind, statusCode, serverMessage), serverMessage, null);
    }

    public StudyExecutionApiException(Kind kind, int statusCode, String message,
                                      String serverMessage, Throwable cause) {
        super(message, cause);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.statusCode = statusCode;
        this.serverMessage = serverMessage;
    }

    public Kind kind() {
        return kind;
    }

    public int statusCode() {
        return statusCode;
    }

    public String serverMessage() {
        return serverMessage;
    }

    private static String buildMessage(Kind kind, int statusCode, String serverMessage) {
        if (serverMessage != null && !serverMessage.isBlank()) {
            return serverMessage;
        }
        return switch (kind) {
            case VALIDATION_ERROR -> "Datos inválidos (" + statusCode + ")";
            case UNAUTHORIZED -> "Sesión no autorizada o expirada (" + statusCode + ")";
            case FORBIDDEN -> "Permisos insuficientes para registrar la ejecución (" + statusCode + ")";
            case NOT_FOUND -> "Cita no encontrada (" + statusCode + ")";
            case CONFLICT -> "La cita ya está completada o el UID DICOM está duplicado (" + statusCode + ")";
            case SERVER_ERROR -> "Error interno del servidor (" + statusCode + ")";
            case CONNECTIVITY_ERROR -> "Error de conexión con el servidor";
            case UNEXPECTED_RESPONSE -> "Respuesta inesperada del servidor (" + statusCode + ")";
        };
    }
}
