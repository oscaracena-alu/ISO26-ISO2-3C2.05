package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AuthResponse;
import es.uclm.esi.iso2.c5.cliente.model.LoginRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AuthException;
import es.uclm.esi.iso2.c5.cliente.security.TokenPersistenceException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.LoginView;

import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Controlador de presentación de CU-COM-01.
 *
 * Implementa el flujo principal y los flujos alternativos del diagrama de
 * secuencia BCE:
 * 
 *   3a: validación local de campos vacíos.
 *   4a/4b: credenciales no válidas (HTTP 401).
 *   5a: cuenta bloqueada o inactiva (HTTP 403).
 *   Error de validación (HTTP 400), error de servidor (5xx) y fallo de red.
 *   Flujo principal: almacenar la sesión y navegar según el rol.
 * 
 *
 * La llamada HTTP se ejecuta fuera del Event Dispatch Thread para no
 * congelar la interfaz. Las actualizaciones de la vista se despachan siempre al
 * EDT.
 */
public class LoginController {

    private final LoginView view;
    private final AuthApiClient authApiClient;
    private final TokenStore tokenStore;
    private final Executor backgroundExecutor;
    private final Consumer<Runnable> uiDispatcher;

    public LoginController(LoginView view, AuthApiClient authApiClient, TokenStore tokenStore) {
        this(view,
                authApiClient,
                tokenStore,
                newDaemonExecutor(),
                SwingUtilities::invokeLater);
    }

    /**
     * Constructor con inyección de ejecutores para pruebas deterministas.
     */
    public LoginController(LoginView view,
                           AuthApiClient authApiClient,
                           TokenStore tokenStore,
                           Executor backgroundExecutor,
                           Consumer<Runnable> uiDispatcher) {
        this.view = Objects.requireNonNull(view, "view");
        this.authApiClient = Objects.requireNonNull(authApiClient, "authApiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.backgroundExecutor = Objects.requireNonNull(backgroundExecutor, "backgroundExecutor");
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher, "uiDispatcher");
    }

    /**
     * Inicializa la vista y registra el manejador de envío del formulario.
     */
    public void init() {
        view.render();
        view.onLoginSubmit(this::handleLogin);
    }

    /**
     * Gestiona un intento de inicio de sesión.
     *
     * @param username identificador introducido por el usuario
     * @param password contraseña en claro; el controlador borra el array al terminar
     */
    public void handleLogin(String username, char[] password) {
        String normalizedUsername = username == null ? "" : username.trim();

        if (normalizedUsername.isEmpty() || password == null || password.length == 0) {
            clearPassword(password);
            view.showErrorMessage("Por favor, introduzca su usuario y su contraseña.");
        } else {
            view.setLoading(true);

            try {
                backgroundExecutor.execute(() -> performLogin(normalizedUsername, password));
            } catch (RuntimeException ex) {
                clearPassword(password);
                view.setLoading(false);
                view.showErrorMessage(
                        "No se pudo iniciar la operación de autenticación. Inténtelo de nuevo.");
            }
        }
    }

    private void performLogin(String username, char[] password) {
        try {
            AuthResponse response = authApiClient.login(
                    new LoginRequest(username, new String(password)));

            SessionToken session = SessionToken.from(response);
            if (session.isExpired()) {
                throw new AuthException(
                        AuthException.Kind.UNEXPECTED_RESPONSE,
                        "La sesión emitida por el servidor ya ha caducado");
            }

            tokenStore.save(session);

            uiDispatcher.accept(() -> {
                view.setLoading(false);
                view.navigateTo(session);
            });
        } catch (AuthException ex) {
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                displayAuthError(ex);
            });
        } catch (TokenPersistenceException ex) {
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                view.showErrorMessage(
                        "No se pudo almacenar la sesión de forma segura. Contacte con soporte.");
            });
        } catch (RuntimeException ex) {
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                view.showErrorMessage(
                        "Se ha producido un error inesperado al iniciar sesión. Inténtelo de nuevo.");
            });
        } finally {
            clearPassword(password);
        }
    }

    private static void clearPassword(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }

    private void displayAuthError(AuthException ex) {
        switch (ex.getKind()) {
            case INVALID_CREDENTIALS -> {
                view.showErrorMessage(
                        "Credenciales no válidas. Compruebe usuario y contraseña.");
                view.clearPassword();
            }
            case ACCOUNT_LOCKED -> view.showBlockedMessage(
                    "Su cuenta se encuentra inactiva o bloqueada. Contacte con soporte.");
            case VALIDATION_ERROR -> view.showErrorMessage(
                    ex.getMessage() != null && !ex.getMessage().isBlank()
                            ? ex.getMessage()
                            : "Los datos introducidos no son válidos.");
            case SERVER_ERROR -> view.showErrorMessage(
                    "Error en el servidor al autenticar. Inténtelo de nuevo más tarde.");
            case CONNECTIVITY_ERROR -> view.showErrorMessage(
                    "Error de conectividad: No es posible conectar con el servidor hospitalario.");
            case UNEXPECTED_RESPONSE -> view.showErrorMessage(
                    "Respuesta inesperada del servidor. Inténtelo de nuevo.");
        }
    }

    private static Executor newDaemonExecutor() {
        return Executors.newSingleThreadExecutor(LoginController::daemonThread);
    }

    private static Thread daemonThread(Runnable runnable) {
        Thread thread = new Thread(runnable, "login-worker");
        thread.setDaemon(true);
        return thread;
    }
}
