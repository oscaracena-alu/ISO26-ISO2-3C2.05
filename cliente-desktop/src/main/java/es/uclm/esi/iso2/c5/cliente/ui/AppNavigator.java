package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.controller.AppointmentAssignController;
import es.uclm.esi.iso2.c5.cliente.controller.ImagingViewerController;
import es.uclm.esi.iso2.c5.cliente.controller.LoginController;
import es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController;
import es.uclm.esi.iso2.c5.cliente.controller.PatientSearchController;
import es.uclm.esi.iso2.c5.cliente.controller.ProcedureCatalogDesktopController;
import es.uclm.esi.iso2.c5.cliente.controller.StudyExecutionController;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.UserRole;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpAppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpImagingApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpProcedureApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpRoleApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpStudyExecutionApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ImagingApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiClient;
import es.uclm.esi.iso2.c5.cliente.net.RoleApiClient;
import es.uclm.esi.iso2.c5.cliente.net.StudyExecutionApiClient;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;

import java.awt.Window;
import java.util.HashMap;
import java.util.Map;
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
 *
 * También registra las acciones de los módulos ya implementados en la vista
 * principal (CU-ADM-01: alta de pacientes desde "Maestro de pacientes").
 */
public class AppNavigator implements Navigator {

    /** Título del módulo de {@code UserRole.ADMISSION} que aloja el alta de pacientes. */
    static final String PATIENT_MASTER_MODULE = "Maestro de pacientes";

    /** Título del módulo que aloja el catálogo de tipos de prueba (CU-SYS-02). */
    static final String PROCEDURE_CATALOG_MODULE = "Tipos de prueba";

    /** Título del módulo que aloja la asignación de citas (CU-ADM-04). */
    static final String APPOINTMENT_ASSIGN_MODULE = "Gestión de citas";

    /** Título del módulo que aloja la consulta de informes e imágenes DICOM (CU-MED-07). */
    static final String IMAGING_REPORTS_MODULE = "Informes clínicos";

    private final AuthApiClient authApiClient;
    private final PatientApiClient patientApiClient;
    private final TokenStore tokenStore;
    private final AppConfig config;
    private SwingLoginView loginView;
    private JFrame currentFrame;

    public AppNavigator(AuthApiClient authApiClient,
                        PatientApiClient patientApiClient,
                        TokenStore tokenStore,
                        AppConfig config) {
        this.authApiClient = Objects.requireNonNull(authApiClient, "authApiClient");
        this.patientApiClient = Objects.requireNonNull(patientApiClient, "patientApiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.config = Objects.requireNonNull(config, "config");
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

         MainFrame mainFrame = new MainFrame(
            session, this::logout, this::openRoleManagement, buildModuleActions(session));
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

        RoleApiClient roleApiClient = new HttpRoleApiClient(config);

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

    /**
     * Acciones de los módulos implementados para el rol de la sesión.
     * Cada nuevo caso de uso del cliente de escritorio añade aquí su entrada.
     */
    private Map<String, MainFrame.ModuleAction> buildModuleActions(SessionToken session) {
        Map<String, MainFrame.ModuleAction> actions = new HashMap<>();

        if (session.userRole() == UserRole.ADMISSION) {
            actions.put(PATIENT_MASTER_MODULE, new MainFrame.ModuleAction(
                    "Buscar / gestionar pacientes",
                    owner -> openPatientSearch(session)));
        }

        if (session.userRole() == UserRole.ADMIN) {
            actions.put(PROCEDURE_CATALOG_MODULE, new MainFrame.ModuleAction(
                    "Gestionar catálogo",
                    owner -> openProcedureCatalog(owner, session)));
        } else if (session.userRole() == UserRole.ADMISSION
                || session.userRole() == UserRole.DOCTOR) {
            actions.put(PROCEDURE_CATALOG_MODULE, new MainFrame.ModuleAction(
                    "Consultar catálogo",
                    owner -> openProcedureCatalog(owner, session)));
        }

        if (session.userRole() == UserRole.ADMISSION || session.userRole() == UserRole.ADMIN) {
            actions.put(APPOINTMENT_ASSIGN_MODULE, new MainFrame.ModuleAction(
                    "Asignar cita",
                    owner -> openAppointmentAssign(owner, session)));
        }

        if (session.userRole() == UserRole.DOCTOR) {
            actions.put("Realización de pruebas", new MainFrame.ModuleAction(
                    "Registrar realización",
                    owner -> openStudyExecution(session)));
            actions.put(IMAGING_REPORTS_MODULE, new MainFrame.ModuleAction(
                    "Consultar informes",
                    owner -> openImagingViewer(session)));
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

    /**
     * CU-ADM-10: abre la ventana de búsqueda y consulta de pacientes.
     */
    public void openPatientSearch(SessionToken session) {
        Rectangle bounds = null;
        int extendedState = JFrame.NORMAL;
        JFrame oldFrame = currentFrame;

        if (oldFrame != null && oldFrame.isDisplayable()) {
            bounds = oldFrame.getBounds();
            extendedState = oldFrame.getExtendedState();
        }

        Runnable newPatientAction = session.userRole() == UserRole.ADMISSION
                ? () -> openPatientRegistration(currentFrame, session)
                : null;

        SwingPatientSearchView searchView = new SwingPatientSearchView(
                session, () -> navigateTo(session), this::logout, newPatientAction);
        if (bounds != null) {
            searchView.setBounds(bounds);
            searchView.setExtendedState(extendedState);
        }
        currentFrame = searchView;

        PatientSearchController controller =
                new PatientSearchController(searchView, patientApiClient, tokenStore);
        controller.init();
        searchView.setVisible(true);

        if (oldFrame != null && oldFrame != searchView) {
            oldFrame.dispose();
        }
    }

    /**
     * CU-ADM-04: abre el formulario de asignación de citas para prescripciones
     * pendientes de programación.
     */
    private void openAppointmentAssign(Window owner, SessionToken session) {
        AppointmentApiClient appointmentApiClient = new HttpAppointmentApiClient(config);
        SwingAppointmentAssignView view = new SwingAppointmentAssignView();

        AppointmentAssignController controller =
                new AppointmentAssignController(view, appointmentApiClient, tokenStore);
        view.setController(controller);
        view.render(owner);
    }

    /**
     * CU-MED-05: reemplaza el marco actual por el formulario de registro de realización
     * de prueba e incidencias, con cabecera y breadcrumbs hacia el Panel Principal.
     */
    private void openStudyExecution(SessionToken session) {
        Rectangle bounds = null;
        int extendedState = JFrame.NORMAL;
        JFrame oldFrame = currentFrame;

        if (oldFrame != null && oldFrame.isDisplayable()) {
            bounds = oldFrame.getBounds();
            extendedState = oldFrame.getExtendedState();
        }

        StudyExecutionApiClient apiClient = new HttpStudyExecutionApiClient(config);
        SwingStudyExecutionView view = new SwingStudyExecutionView(
                session, () -> navigateTo(session), this::logout);
        if (bounds != null) {
            view.setBounds(bounds);
            view.setExtendedState(extendedState);
        }
        currentFrame = view;

        StudyExecutionController controller =
                new StudyExecutionController(view, apiClient, tokenStore);
        view.setController(controller);
        view.setVisible(true);

        if (oldFrame != null && oldFrame != view) {
            oldFrame.dispose();
        }
    }

    /**
     * CU-MED-07: reemplaza el marco actual por la vista de consulta de informes e
     * imágenes DICOM, con cabecera y breadcrumbs hacia el Panel Principal.
     */
    private void openImagingViewer(SessionToken session) {
        Rectangle bounds = null;
        int extendedState = JFrame.NORMAL;
        JFrame oldFrame = currentFrame;

        if (oldFrame != null && oldFrame.isDisplayable()) {
            bounds = oldFrame.getBounds();
            extendedState = oldFrame.getExtendedState();
        }

        ImagingApiClient apiClient = new HttpImagingApiClient(config, tokenStore);
        SwingImagingViewerView view = new SwingImagingViewerView(
                session, () -> navigateTo(session), this::logout);
        if (bounds != null) {
            view.setBounds(bounds);
            view.setExtendedState(extendedState);
        }
        currentFrame = view;

        ImagingViewerController controller =
                new ImagingViewerController(view, apiClient, tokenStore);
        view.setController(controller);
        view.setVisible(true);

        if (oldFrame != null && oldFrame != view) {
            oldFrame.dispose();
        }
    }

    /**
     * CU-SYS-02: abre el catálogo de tipos de prueba. El controlador decide si
     * la sesión puede editar o si el diálogo debe mostrarse en solo lectura.
     */
    private void openProcedureCatalog(Window owner, SessionToken session) {
        ProcedureApiClient procedureApiClient = new HttpProcedureApiClient(config);
        ProcedureCatalogDialog dialog = new ProcedureCatalogDialog(owner, session);

        ProcedureCatalogDesktopController controller =
                new ProcedureCatalogDesktopController(dialog, procedureApiClient, tokenStore);
        controller.init();
        dialog.setVisible(true);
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
