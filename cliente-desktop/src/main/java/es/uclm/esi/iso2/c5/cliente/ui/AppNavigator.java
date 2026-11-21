package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.LoginController;
import es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.UserRole;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;

import java.awt.Window;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Navegador Swing de la aplicación.
 *
 * Es el punto de composición entre la vista de login, el controlador y la
 * vista principal. Al arrancar, si existe una sesión válida almacenada, se
 * restaura directamente la vista principal; en caso contrario se muestra el
 * login.
 *
 * También registra las acciones de los módulos ya implementados en la vista
 * principal (CU-ADM-01: alta de pacientes desde "Maestro de pacientes").
 */
public class AppNavigator implements Navigator {

    /** Título del módulo de {@code UserRole.ADMISSION} que aloja el alta de pacientes. */
    static final String PATIENT_MASTER_MODULE = "Maestro de pacientes";

    private final AuthApiClient authApiClient;
    private final PatientApiClient patientApiClient;
    private final TokenStore tokenStore;
    private SwingLoginView loginView;

    public AppNavigator(AuthApiClient authApiClient,
                        PatientApiClient patientApiClient,
                        TokenStore tokenStore) {
        this.authApiClient = Objects.requireNonNull(authApiClient, "authApiClient");
        this.patientApiClient = Objects.requireNonNull(patientApiClient, "patientApiClient");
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
        if (loginView != null) {
            loginView.dispose();
            loginView = null;
        }

        MainFrame mainFrame = new MainFrame(session, this::logout, buildModuleActions(session));
        mainFrame.setVisible(true);
    }

    /**
     * Acciones de los módulos implementados para el rol de la sesión.
     * Cada nuevo caso de uso del cliente de escritorio añade aquí su entrada.
     */
    private Map<String, MainFrame.ModuleAction> buildModuleActions(SessionToken session) {
        Map<String, MainFrame.ModuleAction> actions = new HashMap<>();

        if (session.userRole() == UserRole.ADMISSION) {
            actions.put(PATIENT_MASTER_MODULE, new MainFrame.ModuleAction(
                    "Dar de alta paciente",
                    owner -> openPatientRegistration(owner, session)));
        }

        return actions;
    }

    /**
     * CU-ADM-01: abre el diálogo modal de alta de pacientes. La llamada bloquea
     * (de forma modal) hasta que el usuario cierra el diálogo.
     */
    private void openPatientRegistration(Window owner, SessionToken session) {
        PatientRegistrationDialog dialog = new PatientRegistrationDialog(owner);

        PatientRegistrationDesktopController controller =
                new PatientRegistrationDesktopController(dialog, patientApiClient, session);
        controller.init();
        dialog.setVisible(true);
    }

    private void logout() {
        tokenStore.clear();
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
