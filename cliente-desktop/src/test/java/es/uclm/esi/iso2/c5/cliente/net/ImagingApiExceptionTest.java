package es.uclm.esi.iso2.c5.cliente.net;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImagingApiExceptionTest {

    @Test
    @DisplayName("Expone kind, statusCode, serverMessage y causa")
    void exposesFieldsAndCause() {
        RuntimeException cause = new RuntimeException("causa");
        ImagingApiException ex = new ImagingApiException(
                ImagingApiException.Kind.NOT_FOUND, 404, "Estudio no encontrado", "detalle", cause);

        assertEquals(ImagingApiException.Kind.NOT_FOUND, ex.kind());
        assertEquals(404, ex.statusCode());
        assertEquals("detalle", ex.serverMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    @DisplayName("Genera mensajes por defecto según el tipo de error")
    void buildsDefaultMessages() {
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.VALIDATION_ERROR, 400, (String) null)
                .getMessage().contains("inválidos"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.UNAUTHORIZED, 401, (String) null)
                .getMessage().contains("expirada"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.FORBIDDEN, 403, (String) null)
                .getMessage().contains("Permisos"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.NOT_FOUND, 404, (String) null)
                .getMessage().contains("no encontrado"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.SERVER_ERROR, 500, (String) null)
                .getMessage().contains("interno"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.SERVER_ERROR, 502, (String) null)
                .getMessage().contains("PACS"));
        assertTrue(new ImagingApiException(
                ImagingApiException.Kind.UNEXPECTED_RESPONSE, 418, (String) null)
                .getMessage().contains("inesperada"));
    }

    @Test
    @DisplayName("Los constructores simples no tienen código HTTP ni mensaje de servidor")
    void simpleConstructorsHaveNoStatus() {
        ImagingApiException simple = new ImagingApiException(
                ImagingApiException.Kind.CONNECTIVITY_ERROR, "No se pudo conectar");
        assertEquals(0, simple.statusCode());
        assertNull(simple.serverMessage());
        assertEquals("No se pudo conectar", simple.getMessage());

        ImagingApiException withCause = new ImagingApiException(
                ImagingApiException.Kind.CONNECTIVITY_ERROR, "Interrumpida", new RuntimeException());
        assertEquals(0, withCause.statusCode());
        assertNull(withCause.serverMessage());
    }

    @Test
    @DisplayName("Rechaza un kind nulo")
    void rejectsNullKind() {
        assertThrows(NullPointerException.class, () -> new ImagingApiException(null, "mensaje"));
    }
}
