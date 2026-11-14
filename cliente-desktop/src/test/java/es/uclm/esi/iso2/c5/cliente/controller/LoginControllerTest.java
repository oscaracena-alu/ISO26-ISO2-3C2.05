package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AuthResponse;
import es.uclm.esi.iso2.c5.cliente.model.LoginRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AuthException;
import es.uclm.esi.iso2.c5.cliente.security.TokenPersistenceException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.LoginView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginControllerTest {

    private static final String VALID_TOKEN = jwt(
            Instant.now().getEpochSecond(),
            Instant.now().plusSeconds(3600).getEpochSecond());

    private FakeLoginView view;
    private InMemoryTokenStore tokenStore;

    @BeforeEach
    void setUp() {
        view = new FakeLoginView();
        tokenStore = new InMemoryTokenStore();
    }

    @Test
    void initRendersViewAndRegistersSubmitHandler() {
        LoginController controller = controller((request) -> {
            throw new AssertionError("No debe llamarse a la API");
        });

        controller.init();

        assertTrue(view.rendered);
        assertNotNull(view.submitHandler);
    }

    @Test
    void emptyUsernameShowsValidationMessageWithoutCallingApi() {
        AtomicBoolean called = new AtomicBoolean();
        LoginController controller = controller(new RecordingAuthApiClient(
                called, new AuthResponse(VALID_TOKEN, "DOCTOR", "Dra. García")));

        char[] password = "secret123".toCharArray();
        controller.handleLogin("   ", password);

        assertTrue(view.errorMessage.contains("usuario y su contraseña"));
        assertFalse(called.get());
        assertFalse(view.loading);
        assertFalse(view.navigated);
        assertTrue(tokenStore.load().isEmpty());
        assertArrayEquals(new char[password.length], password);
    }

    @Test
    void emptyPasswordShowsValidationMessageAndClearsBuffer() {
        LoginController controller = controller((request) -> {
            throw new AssertionError("No debe llamarse a la API");
        });

        char[] password = new char[0];
        controller.handleLogin("doctor.garcia", password);

        assertTrue(view.errorMessage.contains("usuario y su contraseña"));
        assertFalse(view.navigated);
    }

    @Test
    void successfulLoginStoresSessionAndNavigates() {
        AuthResponse response = new AuthResponse(VALID_TOKEN, "DOCTOR", "Dra. García");
        LoginController controller = controller((request) -> response);

        char[] password = "secret123".toCharArray();
        controller.handleLogin("  doctor.garcia  ", password);

        assertNull(view.errorMessage);
        assertNull(view.blockedMessage);
        assertFalse(view.loading);
        assertTrue(view.navigated);
        assertSame(response.role(), view.navigatedSession.role());
        assertEquals(VALID_TOKEN, view.navigatedSession.token());
        assertEquals(VALID_TOKEN, tokenStore.load().orElseThrow().token());
        assertArrayEquals(new char[password.length], password);
    }

    @Test
    void invalidCredentialsShowErrorAndClearPasswordField() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.INVALID_CREDENTIALS, 401,
                    "Credenciales no válidas");
        });

        controller.handleLogin("doctor.garcia", "wrong".toCharArray());

        assertTrue(view.errorMessage.contains("Credenciales no válidas"));
        assertTrue(view.passwordCleared);
        assertFalse(view.navigated);
        assertFalse(view.loading);
        assertTrue(tokenStore.load().isEmpty());
    }

    @Test
    void blockedAccountShowsBlockedAlert() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.ACCOUNT_LOCKED, 403,
                    "La cuenta se encuentra bloqueada");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertNotNull(view.blockedMessage);
        assertTrue(view.blockedMessage.contains("inactiva o bloqueada"));
        assertNull(view.errorMessage);
        assertFalse(view.navigated);
    }

    @Test
    void validationErrorShowsServerMessage() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.VALIDATION_ERROR, 400,
                    "El usuario es obligatorio");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertEquals("El usuario es obligatorio", view.errorMessage);
        assertFalse(view.navigated);
    }

    @Test
    void validationErrorWithoutMessageShowsGenericText() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.VALIDATION_ERROR, 400, "   ");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertEquals("Los datos introducidos no son válidos.", view.errorMessage);
    }

    @Test
    void serverErrorShowsServerAlert() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.SERVER_ERROR, 500, "Error interno");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertTrue(view.errorMessage.contains("Error en el servidor"));
        assertFalse(view.navigated);
    }

    @Test
    void connectivityErrorShowsConnectivityAlert() {
        LoginController controller = controller((request) -> {
            throw new AuthException(AuthException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertTrue(view.errorMessage.contains("Error de conectividad"));
        assertFalse(view.navigated);
    }

    @Test
    void expiredTokenIsRejectedAndNotStored() {
        String expiredToken = jwt(
                Instant.now().minusSeconds(7200).getEpochSecond(),
                Instant.now().minusSeconds(3600).getEpochSecond());
        LoginController controller = controller(
                (request) -> new AuthResponse(expiredToken, "DOCTOR", "Dra. García"));

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertTrue(view.errorMessage.contains("Respuesta inesperada"));
        assertFalse(view.navigated);
        assertTrue(tokenStore.load().isEmpty());
    }

    @Test
    void persistenceFailureShowsSecureStorageAlert() {
        tokenStore.failOnSave = true;
        LoginController controller = controller(
                (request) -> new AuthResponse(VALID_TOKEN, "DOCTOR", "Dra. García"));

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertTrue(view.errorMessage.contains("almacenar la sesión de forma segura"));
        assertFalse(view.navigated);
        assertFalse(view.loading);
    }

    @Test
    void unexpectedRuntimeErrorShowsGenericAlert() {
        LoginController controller = controller((request) -> {
            throw new IllegalStateException("fallo inesperado");
        });

        controller.handleLogin("doctor.garcia", "secret123".toCharArray());

        assertTrue(view.errorMessage.contains("error inesperado"));
        assertFalse(view.navigated);
        assertFalse(view.loading);
    }

    @Test
    void rejectedBackgroundTaskRestoresFormAndClearsPassword() {
        LoginController controller = new LoginController(
                view,
                (request) -> new AuthResponse(VALID_TOKEN, "DOCTOR", "Dra. García"),
                tokenStore,
                runnable -> {
                    throw new RejectedExecutionException("sin hilos");
                },
                Runnable::run);

        char[] password = "secret123".toCharArray();
        controller.handleLogin("doctor.garcia", password);

        assertTrue(view.errorMessage.contains("No se pudo iniciar la operación"));
        assertFalse(view.loading);
        assertFalse(view.navigated);
        assertArrayEquals(new char[password.length], password);
    }

    private LoginController controller(AuthApiClient apiClient) {
        return new LoginController(view, apiClient, tokenStore, Runnable::run, Runnable::run);
    }

    private static String jwt(long issuedAt, long expiresAt) {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString(
                "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(
                ("{\"sub\":\"doctor.garcia\",\"iat\":" + issuedAt + ",\"exp\":" + expiresAt + "}")
                        .getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".firma";
    }

    private static final class FakeLoginView implements LoginView {

        private boolean rendered;
        private BiConsumer<String, char[]> submitHandler;
        private String errorMessage;
        private String blockedMessage;
        private boolean loading;
        private boolean passwordCleared;
        private boolean navigated;
        private SessionToken navigatedSession;
        private boolean disposed;

        @Override
        public void render() {
            rendered = true;
        }

        @Override
        public void onLoginSubmit(BiConsumer<String, char[]> handler) {
            this.submitHandler = handler;
        }

        @Override
        public void showErrorMessage(String message) {
            this.errorMessage = message;
        }

        @Override
        public void showBlockedMessage(String message) {
            this.blockedMessage = message;
        }

        @Override
        public void setLoading(boolean loading) {
            this.loading = loading;
        }

        @Override
        public void clearPassword() {
            this.passwordCleared = true;
        }

        @Override
        public void navigateTo(SessionToken session) {
            this.navigated = true;
            this.navigatedSession = session;
        }

        @Override
        public void disposeView() {
            this.disposed = true;
        }
    }

    private static final class RecordingAuthApiClient implements AuthApiClient {

        private final AtomicBoolean called;
        private final AuthResponse response;

        private RecordingAuthApiClient(AtomicBoolean called, AuthResponse response) {
            this.called = called;
            this.response = response;
        }

        @Override
        public AuthResponse login(LoginRequest request) {
            called.set(true);
            return response;
        }
    }

    private static final class InMemoryTokenStore implements TokenStore {

        private SessionToken session;
        private boolean failOnSave;

        @Override
        public Optional<SessionToken> load() {
            return Optional.ofNullable(session);
        }

        @Override
        public void save(SessionToken session) {
            if (failOnSave) {
                throw new TokenPersistenceException(
                        "fallo simulado", new IllegalStateException("disco lleno"));
            }
            this.session = session;
        }

        @Override
        public void clear() {
            this.session = null;
        }
    }
}
