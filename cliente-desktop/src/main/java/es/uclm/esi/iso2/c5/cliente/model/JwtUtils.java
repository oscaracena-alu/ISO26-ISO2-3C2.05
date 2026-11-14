package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;

/**
 * Utilidades de lectura del payload de un JWT.
 *
 * Importante: el cliente no verifica la firma del token.
 * La validación criptográfica es responsabilidad exclusiva del servidor. Aquí
 * solo se extraen {@code iat}/{@code exp} para conocer la caducidad local de la
 * sesión y poder descartar tokens caducados almacenados en disco.
 */
public final class JwtUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JwtUtils() {
    }

    public static Instant extractExpiration(String token) {
        return extractInstant(token, "exp");
    }

    public static Instant extractIssuedAt(String token) {
        return extractInstant(token, "iat");
    }

    private static Instant extractInstant(String token, String claim) {
        Instant result = null;
        JsonNode payload = readPayload(token);

        if (payload != null) {
            JsonNode value = payload.get(claim);
            if (value != null && value.isNumber()) {
                long epochSecond = value.asLong();
                if (epochSecond > 0) {
                    try {
                        result = Instant.ofEpochSecond(epochSecond);
                    } catch (DateTimeException ignored) {
                        result = null;
                    }
                }
            }
        }

        return result;
    }

    private static JsonNode readPayload(String token) {
        JsonNode payload = null;

        if (token != null) {
            String[] parts = token.split("\\.");
            if (parts.length == 3) {
                try {
                    byte[] decodedPayload = Base64.getUrlDecoder().decode(parts[1]);
                    payload = MAPPER.readTree(decodedPayload);
                } catch (IllegalArgumentException | IOException ignored) {
                    payload = null;
                }
            }
        }

        return payload;
    }
}
