package es.uclm.esi.iso2.c5.cliente.security;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import java.util.Optional;

/**
 * Contrato de persistencia local de la sesión autenticada.
 */
public interface TokenStore {

    /**
     * Recupera la sesión almacenada. Devuelve vacío si no existe, está corrupta
     * o ha caducado.
     */
    Optional<SessionToken> load();

    /**
     * Almacena la sesión de forma segura.
     *
     * @throws TokenPersistenceException si no se puede escribir el almacén
     */
    void save(SessionToken session);

    /**
     * Elimina la sesión almacenada (cierre de sesión).
     */
    void clear();
}
