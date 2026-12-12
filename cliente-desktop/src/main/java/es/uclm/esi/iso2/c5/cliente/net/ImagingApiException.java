package es.uclm.esi.iso2.c5.cliente.net;

import java.util.Objects;

/**
 * Excepción lanzada ante fallos HTTP o de red al consultar informes e imágenes DICOM
 * (CU-MED-07, D-032).
 */
public class ImagingApiException extends Exception {

    public enum Kind {
        VALIDATION_ERROR,
        UNAUTHORIZED,
        FORBIDDEN,
        NOT_FOUND,
        SERVER_ERROR,
        CONNECTIVITY_ERROR,
        UNEXPECTED_RESPONSE
    }

    private final Kind kind;
    private final int statusCode;
    private final String serverMessage;

    public ImagingApiException(Kind kind, String message) {
        this(kind, 0, message, null, null);
    }

    public ImagingApiException(Kind kind, String message, Throwable cause) {
        this(kind, 0, message, null, cause);
    }

    public ImagingApiException(Kind kind, int statusCode, String serverMessage) {
        this(kind, statusCode, buildMessage(kind, statusCode, serverMessage), serverMessage, null);
    }

    public ImagingApiException(Kind kind, int statusCode, String message,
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
            case VALIDATION_ERROR -> "Datos de consulta inválidos (" + statusCode + ")";
            case UNAUTHORIZED -> "Sesión no autorizada o expirada (" + statusCode + ")";
            case FORBIDDEN -> "Permisos insuficientes para consultar informes e imágenes (" + statusCode + ")";
            case NOT_FOUND -> "Paciente o estudio DICOM no encontrado (" + statusCode + ")";
            case SERVER_ERROR -> statusCode == 502
                    ? "Servicio PACS no disponible (" + statusCode + ")"
                    : "Error interno del servidor (" + statusCode + ")";
            case CONNECTIVITY_ERROR -> "Error de conexión con el servidor";
            case UNEXPECTED_RESPONSE -> "Respuesta inesperada del servidor (" + statusCode + ")";
        };
    }
}
