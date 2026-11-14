package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.AuthResponse;
import es.uclm.esi.iso2.c5.cliente.model.LoginRequest;

/**
 * Contrato de acceso al endpoint de autenticación.
 *
 * Se define como interfaz para poder sustituirlo por dobles de prueba y para
 * desacoplar el controlador de la implementación HTTP concreta (D-013).
 */
public interface AuthApiClient {

    /**
     * Autentica al usuario contra el servidor.
     *
     * @param request credenciales acordadas
     * @return respuesta con token JWT, rol y nombre
     * @throws AuthException si el servidor rechaza la petición o no es accesible
     */
    AuthResponse login(LoginRequest request) throws AuthException;
}
