package es.uclm.esi.iso2.c5.cliente.net;

import java.util.Objects;

/**
 * Excepción lanzada ante fallos en la comunicación HTTP con los endpoints RBAC (CU-SYS-03).
 */
public class RoleApiException extends Exception {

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

    public RoleApiException(Kind kind, String message) {
        this(kind, 0, message, null, null);
    }

    public RoleApiException(Kind kind, String message, Throwable cause) {
        this(kind, 0, message, null, cause);
    }

    public RoleApiException(Kind kind, int statusCode, String serverMessage) {
        this(kind, statusCode, buildMessage(kind, statusCode, serverMessage), serverMessage, null);
    }

    public RoleApiException(Kind kind, int statusCode, String message, String serverMessage, Throwable cause) {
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
            case VALIDATION_ERROR -> "Los datos de la petición no son válidos (HTTP 400).";
            case UNAUTHORIZED -> "La sesión ha expirado o las credenciales no son válidas (HTTP 401).";
            case FORBIDDEN -> "No dispone de permisos administrativos para esta operación (HTTP 403).";
            case NOT_FOUND -> "El recurso solicitado no fue encontrado (HTTP 404).";
            case CONFLICT -> "Conflicto con el estado actual del recurso (HTTP 409).";
            case SERVER_ERROR -> "Error interno del servidor (HTTP 500).";
            case CONNECTIVITY_ERROR -> "Error de conexión con el servidor.";
            case UNEXPECTED_RESPONSE -> "Respuesta inesperada del servidor (HTTP " + statusCode + ").";
        };
    }
}
