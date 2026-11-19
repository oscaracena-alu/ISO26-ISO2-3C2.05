package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.LoginController;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;

import javax.swing.JFrame;
import java.awt.Rectangle;
import java.util.Objects;
import java.util.Optional;

/**
 * Navegador Swing de la aplicación.
 *
 * Es el punto de composición entre la vista de login, el controlador y la
 * vista principal. Al arrancar, si existe una sesión válida almacenada, se
 * restaura directamente la vista principal; en caso contrario se muestra el
 * login.
 */
public class AppNavigator implements Navigator {

    private final AuthApiClient authApiClient;
    private final TokenStore tokenStore;
    private SwingLoginView loginView;
    private JFrame currentFrame;

    public AppNavigator(AuthApiClient authApiClient, TokenStore tokenStore) {
        this.authApiClient = Objects.requireNonNull(authApiClient, "authApiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
    }

    /**
     * Arranca la aplicación mostrando la vista que corresponda.
     */
    public void start() {
        showLoginOrMain();
    }

    @Override
    public void navigateTo(SessionToken session) {
        Rectangle bounds = null;
        int extendedState = JFrame.NORMAL;
        JFrame oldFrame = currentFrame;

        if (oldFrame != null && oldFrame.isDisplayable()) {
            bounds = oldFrame.getBounds();
            extendedState = oldFrame.getExtendedState();
        }

        if (loginView != null) {
            loginView.dispose();
            loginView = null;
        }

        MainFrame mainFrame = new MainFrame(session, this::logout, this::openRoleManagement);
        if (bounds != null) {
            mainFrame.setBounds(bounds);
            mainFrame.setExtendedState(extendedState);
        }
        mainFrame.setVisible(true);
        currentFrame = mainFrame;

        if (oldFrame != null && oldFrame != mainFrame) {
            oldFrame.dispose();
        }
    }

    public void openRoleManagement(SessionToken session) {
        Rectangle bounds = null;
        int extendedState = JFrame.NORMAL;
        JFrame oldFrame = currentFrame;

        if (oldFrame != null && oldFrame.isDisplayable()) {
            bounds = oldFrame.getBounds();
            extendedState = oldFrame.getExtendedState();
        }

        es.uclm.esi.iso2.c5.cliente.config.AppConfig config =
                es.uclm.esi.iso2.c5.cliente.config.AppConfig.fromEnvironment();
        es.uclm.esi.iso2.c5.cliente.net.RoleApiClient roleApiClient =
                new es.uclm.esi.iso2.c5.cliente.net.HttpRoleApiClient(config);

        SwingRoleManagementView roleView = new SwingRoleManagementView(
                session, () -> navigateTo(session), this::logout);
        if (bounds != null) {
            roleView.setBounds(bounds);
            roleView.setExtendedState(extendedState);
        }
        currentFrame = roleView;

        es.uclm.esi.iso2.c5.cliente.controller.RoleManagementController controller =
                new es.uclm.esi.iso2.c5.cliente.controller.RoleManagementController(roleView, roleApiClient, tokenStore);
        controller.init();

        if (oldFrame != null && oldFrame != roleView) {
            oldFrame.dispose();
        }
    }

    private void logout() {
        tokenStore.clear();
        if (currentFrame != null) {
            currentFrame.dispose();
            currentFrame = null;
        }
        showLoginOrMain();
    }

    private void showLoginOrMain() {
        Optional<SessionToken> storedSession = tokenStore.load();
        if (storedSession.isPresent()) {
            navigateTo(storedSession.get());
        } else {
            showLogin();
        }
    }

    private void showLogin() {
        SwingLoginView view = new SwingLoginView(this);
        this.loginView = view;

        LoginController controller = new LoginController(view, authApiClient, tokenStore);
        controller.init();
        view.setVisible(true);
    }
}
