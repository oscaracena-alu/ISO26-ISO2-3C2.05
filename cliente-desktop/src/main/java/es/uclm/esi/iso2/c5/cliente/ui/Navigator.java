package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

/**
 * Contrato de navegación entre vistas de la aplicación.
 */
public interface Navigator {

    /**
     * Abre la vista principal adecuada para la sesión y el rol indicados.
     */
    void navigateTo(SessionToken session);
}
