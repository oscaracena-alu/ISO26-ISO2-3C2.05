package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.PatientSearchView;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Controlador de presentación (Humble View, D-030) para búsqueda y consulta de pacientes (CU-ADM-10).
 */
public class PatientSearchController {

    private static final String DNI_LETTERS = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final Pattern DNI_PATTERN = Pattern.compile("^\\d{8}[A-Z]$");

    private final PatientSearchView view;
    private final PatientApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;
    private volatile boolean loading;

    public PatientSearchController(
            PatientSearchView view,
            PatientApiClient apiClient,
            TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(),
                SwingUtilities::invokeLater);
    }

    public PatientSearchController(
            PatientSearchView view,
            PatientApiClient apiClient,
            TokenStore tokenStore,
            Executor asyncExecutor,
            Executor uiExecutor) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
    }

    public void init() {
        view.bindEvents(this::search, this::viewPatientDetails, this::clearFilters);
        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().isExpired()) {
            view.showErrorMessage("Sesión no válida o caducada. Inicie sesión de nuevo.");
            view.navigateToLogin();
        }
    }

    public void search(PatientSearchCriteria rawCriteria) {
        if (loading) {
            return;
        }
        PatientSearchCriteria criteria = sanitizeCriteria(rawCriteria);
        String validationError = validateCriteria(criteria);
        if (validationError != null) {
            view.showWarningMessage(validationError);
            return;
        }

        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().isExpired()) {
            view.showErrorMessage("Sesión no válida o caducada. Inicie sesión de nuevo.");
            view.navigateToLogin();
            return;
        }

        String token = session.get().token();
        loading = true;
        view.setLoading(true);

        asyncExecutor.execute(() -> {
            try {
                List<PatientSummaryModel> patients = apiClient.searchPatients(criteria, token);
                uiExecutor.execute(() -> {
                    loading = false;
                    if (!view.isViewActive()) {
                        return;
                    }
                    view.setLoading(false);
                    view.setPatients(patients);
                    if (patients == null || patients.isEmpty()) {
                        view.showInfoMessage("No se encontraron pacientes coincidentes.");
                    }
                });
            } catch (PatientApiException ex) {
                handleApiException(ex);
            }
        });
    }

    public void viewPatientDetails(Long patientId) {
        if (loading) {
            return;
        }
        if (patientId == null || patientId <= 0) {
            view.showWarningMessage("Seleccione un paciente de la lista para ver su ficha.");
            return;
        }

        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().isExpired()) {
            view.showErrorMessage("Sesión no válida o caducada. Inicie sesión de nuevo.");
            view.navigateToLogin();
            return;
        }

        String token = session.get().token();
        loading = true;
        view.setLoading(true);

        asyncExecutor.execute(() -> {
            try {
                PatientDetailModel detail = apiClient.getPatientById(patientId, token);
                uiExecutor.execute(() -> {
                    loading = false;
                    if (!view.isViewActive()) {
                        return;
                    }
                    view.setLoading(false);
                    view.showPatientDetails(detail);
                });
            } catch (PatientApiException ex) {
                handleApiException(ex);
            }
        });
    }

    public void clearFilters() {
        view.clearFilters();
    }

    private void handleApiException(PatientApiException ex) {
        uiExecutor.execute(() -> {
            loading = false;
            if (!view.isViewActive()) {
                return;
            }
            view.setLoading(false);
            switch (ex.getKind()) {
                case UNAUTHORIZED -> {
                    tokenStore.clear();
                    view.showErrorMessage("Su sesión ha caducado. Vuelva a iniciar sesión.");
                    view.navigateToLogin();
                }
                case FORBIDDEN -> view.showErrorMessage(
                        "Acceso no autorizado: su rol no tiene permisos para consultar pacientes.");
                case NOT_FOUND -> view.showErrorMessage(
                        "El paciente solicitado no existe en el sistema.");
                case VALIDATION_ERROR -> view.showWarningMessage(ex.getMessage());
                case CONNECTIVITY_ERROR -> view.showErrorMessage(
                        "No se pudo conectar con el servidor hospitalario.");
                default -> view.showErrorMessage(
                        ex.getMessage() != null ? ex.getMessage() : "Error inesperado en el servidor.");
            }
        });
    }

    private PatientSearchCriteria sanitizeCriteria(PatientSearchCriteria raw) {
        if (raw == null) {
            return PatientSearchCriteria.empty();
        }
        String dni = trimToNull(raw.dni());
        if (dni != null) {
            dni = dni.toUpperCase(Locale.ROOT);
        }
        return new PatientSearchCriteria(
                dni,
                trimToNull(raw.sip()),
                trimToNull(raw.name()),
                trimToNull(raw.birthDate()),
                raw.active());
    }

    private String validateCriteria(PatientSearchCriteria criteria) {
        if (criteria.dni() != null) {
            if (!DNI_PATTERN.matcher(criteria.dni()).matches()) {
                return "El DNI debe tener 8 dígitos seguidos de una letra.";
            }
            int num = Integer.parseInt(criteria.dni().substring(0, 8));
            char expected = DNI_LETTERS.charAt(num % 23);
            if (criteria.dni().charAt(8) != expected) {
                return "La letra de control del DNI no es válida.";
            }
        }
        if (criteria.birthDate() != null) {
            try {
                LocalDate date = LocalDate.parse(criteria.birthDate());
                if (date.isAfter(LocalDate.now())) {
                    return "La fecha de nacimiento no puede ser posterior a hoy.";
                }
            } catch (DateTimeParseException ex) {
                return "La fecha de nacimiento debe tener formato AAAA-MM-DD.";
            }
        }
        return null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
