package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import java.util.function.BiConsumer;

/**
 * Contrato de la vista de login (frontera de presentación).
 *
 * El controlador depende de esta interfaz y no de Swing, lo que permite
 * probar el flujo completo con una vista falsa sin crear ventanas reales.
 */
public interface LoginView {

    /**
     * Aplica el estado inicial y solicita el foco en el primer campo.
     */
    void render();

    /**
     * Registra el manejador invocado al enviar el formulario.
     */
    void onLoginSubmit(BiConsumer<String, char[]> handler);

    /**
     * Muestra una alerta de error.
     */
    void showErrorMessage(String message);

    /**
     * Muestra una alerta de cuenta bloqueada o inactiva.
     */
    void showBlockedMessage(String message);

    /**
     * Activa o desactiva el estado de carga del formulario.
     */
    void setLoading(boolean loading);

    /**
     * Vacía el campo de contraseña y devuelve el foco.
     */
    void clearPassword();

    /**
     * Navega a la vista principal correspondiente a la sesión autenticada.
     */
    void navigateTo(SessionToken session);

    /**
     * Libera los recursos de la vista.
     */
    void disposeView();
}
