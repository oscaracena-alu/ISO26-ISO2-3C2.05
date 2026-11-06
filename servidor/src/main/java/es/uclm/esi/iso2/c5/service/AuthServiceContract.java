package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.AuthResponse;
import es.uclm.esi.iso2.c5.dto.LoginRequest;

/**
 * Contrato de interfaz del servicio de autenticación para desacoplamiento e inversión de dependencias.
 */
public interface AuthServiceContract {

    /**
     * Autentica a un usuario contrastando sus credenciales y emite un token de sesión.
     *
     * @param request credenciales de inicio de sesión
     * @return respuesta de autenticación con token JWT y datos de rol/nombre
     */
    AuthResponse login(LoginRequest request);
}
