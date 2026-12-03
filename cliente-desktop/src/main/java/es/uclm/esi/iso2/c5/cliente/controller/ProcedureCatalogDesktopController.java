package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.UserRole;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.ProcedureCatalogView;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Controlador del catálogo de tipos de prueba para el cliente de escritorio
 * (CU-SYS-02).
 *
 * <p>Coordina la carga, el alta, la edición y la baja lógica (D-035) contra la
 * API REST, valida las reglas de negocio antes de enviar la petición y aplica
 * en cliente los filtros que el servidor no puede combinar (D-037).</p>
 */
public class ProcedureCatalogDesktopController {

    private static final int NAME_MIN_LENGTH = 2;
    private static final int NAME_MAX_LENGTH = 100;
    private static final int MODALITY_MAX_LENGTH = 100;
    private static final int PREPARATION_MAX_LENGTH = 500;
    private static final int DURATION_MIN_MINUTES = 1;
    private static final int DURATION_MAX_MINUTES = 240;

    private final ProcedureCatalogView view;
    private final ProcedureApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;

    private List<ProcedureModel> cachedProcedures = new ArrayList<>();
    private List<String> cachedModalities = new ArrayList<>();
    private ProcedureFilter currentFilter = ProcedureFilter.empty();
    private boolean readOnly;

    public ProcedureCatalogDesktopController(ProcedureCatalogView view,
                                             ProcedureApiClient apiClient,
                                             TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "procedure-controller-worker");
                    t.setDaemon(true);
                    return t;
                }),
                SwingUtilities::invokeLater);
    }

    public ProcedureCatalogDesktopController(ProcedureCatalogView view,
                                             ProcedureApiClient apiClient,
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
        this.readOnly = resolveReadOnly();
        view.setReadOnly(readOnly);
        bindEvents();
        view.render();
        loadProcedures(currentFilter);
    }

    private void bindEvents() {
        view.onRefreshRequested(() -> loadProcedures(currentFilter));
        view.onCreateRequested(this::handleOpenCreateDialog);
        view.onEditRequested(this::handleOpenEditDialog);
        view.onDeactivateRequested(this::handleDeactivateRequest);
        view.onFilterChanged(this::loadProcedures);
        view.onSaveNewProcedure(this::handleCreateProcedureSubmit);
        view.onSaveUpdatedProcedure(this::handleUpdateProcedureSubmit);
    }

    /**
     * Carga el catálogo aplicando los filtros indicados.
     */
    public void loadProcedures(ProcedureFilter filter) {
        ProcedureFilter effectiveFilter = filter != null ? filter : ProcedureFilter.empty();
        this.currentFilter = effectiveFilter;

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                List<ProcedureModel> fetched = apiClient.listProcedures(effectiveFilter, token);
                List<ProcedureModel> refined = applyClientFilters(fetched, effectiveFilter);
                List<String> modalities = mergeModalities(cachedModalities, collectModalities(fetched));

                uiExecutor.execute(() -> {
                    this.cachedProcedures = new ArrayList<>(refined);
                    this.cachedModalities = new ArrayList<>(modalities);
                    view.setAvailableModalities(this.cachedModalities);
                    view.displayProcedures(this.cachedProcedures);
                    view.setLoading(false);
                });
            } catch (ProcedureApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage(
                            "Error inesperado al cargar el catálogo de tipos de prueba: " + ex.getMessage());
                });
            }
        });
    }

    private void handleOpenCreateDialog() {
        if (readOnly) {
            view.showErrorMessage("Su rol no permite modificar el catálogo de tipos de prueba.");
            return;
        }
        view.openCreateProcedureDialog(cachedModalities);
    }

    private void handleOpenEditDialog(ProcedureModel procedure) {
        if (procedure == null) {
            view.showWarningMessage("Seleccione un tipo de prueba primero.");
            return;
        }
        if (readOnly) {
            view.showErrorMessage("Su rol no permite modificar el catálogo de tipos de prueba.");
            return;
        }
        view.openEditProcedureDialog(procedure, cachedModalities);
    }

    /**
     * Valida y envía el alta de un tipo de prueba.
     */
    public void handleCreateProcedureSubmit(ProcedureCreateRequest request) {
        if (readOnly) {
            view.showErrorMessage("Su rol no permite modificar el catálogo de tipos de prueba.");
            return;
        }

        String validationError = validateCreateRequest(request);
        if (validationError != null) {
            view.showErrorMessage(validationError);
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                ProcedureModel created = apiClient.createProcedure(request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.closeProcedureDialog();
                    view.showSuccessMessage("Tipo de prueba '" + created.name() + "' creado correctamente.");
                    loadProcedures(currentFilter);
                });
            } catch (ProcedureApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al crear el tipo de prueba: " + ex.getMessage());
                });
            }
        });
    }

    /**
     * Valida y envía la actualización de un tipo de prueba.
     */
    public void handleUpdateProcedureSubmit(Long procedureId, ProcedureUpdateRequest request) {
        if (procedureId == null) {
            view.showErrorMessage("Identificador de tipo de prueba no válido.");
            return;
        }
        if (readOnly) {
            view.showErrorMessage("Su rol no permite modificar el catálogo de tipos de prueba.");
            return;
        }

        String validationError = validateUpdateRequest(request);
        if (validationError != null) {
            view.showErrorMessage(validationError);
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                ProcedureModel updated = apiClient.updateProcedure(procedureId, request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.closeProcedureDialog();
                    view.showSuccessMessage("Tipo de prueba '" + updated.name() + "' actualizado correctamente.");
                    loadProcedures(currentFilter);
                });
            } catch (ProcedureApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al actualizar el tipo de prueba: " + ex.getMessage());
                });
            }
        });
    }

    /**
     * Pide confirmación y aplica la baja lógica del tipo de prueba (D-035).
     */
    public void handleDeactivateRequest(ProcedureModel procedure) {
        if (procedure == null) {
            view.showWarningMessage("Seleccione un tipo de prueba primero.");
            return;
        }
        if (procedure.id() == null) {
            view.showErrorMessage("No se ha podido identificar el tipo de prueba.");
            return;
        }
        if (readOnly) {
            view.showErrorMessage("Su rol no permite modificar el catálogo de tipos de prueba.");
            return;
        }
        if (!procedure.active()) {
            view.showWarningMessage("El tipo de prueba ya está inactivo.");
            return;
        }

        view.promptDeactivateConfirmation(procedure, () -> executeDeactivate(procedure));
    }

    private void executeDeactivate(ProcedureModel procedure) {
        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                apiClient.updateProcedure(procedure.id(), ProcedureUpdateRequest.deactivate(procedure), token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccessMessage("Tipo de prueba '" + procedure.name() + "' desactivado correctamente.");
                    loadProcedures(currentFilter);
                });
            } catch (ProcedureApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage(
                            "Error inesperado al desactivar el tipo de prueba: " + ex.getMessage());
                });
            }
        });
    }

    /**
     * Refina en cliente la respuesta del servidor (D-037).
     */
    List<ProcedureModel> applyClientFilters(List<ProcedureModel> source, ProcedureFilter filter) {
        List<ProcedureModel> refined = new ArrayList<>();
        if (source == null) {
            return refined;
        }

        ProcedureFilter criteria = filter != null ? filter : ProcedureFilter.empty();
        String name = criteria.name().toLowerCase(Locale.ROOT);
        String modality = criteria.modality().toLowerCase(Locale.ROOT);

        for (ProcedureModel procedure : source) {
            if (procedure == null) {
                continue;
            }
            if (!name.isEmpty()
                    && !procedure.name().toLowerCase(Locale.ROOT).contains(name)) {
                continue;
            }
            if (!modality.isEmpty()
                    && !procedure.type().toLowerCase(Locale.ROOT).equals(modality)) {
                continue;
            }
            if (criteria.active() != null && procedure.active() != criteria.active()) {
                continue;
            }
            refined.add(procedure);
        }
        return refined;
    }

    /**
     * Recoge las modalidades distintas del catálogo para las sugerencias
     * (D-038).
     */
    List<String> collectModalities(List<ProcedureModel> procedures) {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (procedures != null) {
            for (ProcedureModel procedure : procedures) {
                if (procedure != null && !procedure.type().isBlank()) {
                    names.add(procedure.type());
                }
            }
        }
        return new ArrayList<>(names);
    }

    /**
     * Une las modalidades conocidas con las de la última respuesta para que el
     * filtro no pierda la opción seleccionada.
     */
    List<String> mergeModalities(List<String> known, List<String> found) {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (known != null) {
            known.stream().filter(name -> name != null && !name.isBlank()).forEach(names::add);
        }
        if (found != null) {
            found.stream().filter(name -> name != null && !name.isBlank()).forEach(names::add);
        }
        return new ArrayList<>(names);
    }

    // Validaciones de lógica cliente (MINIMAX)
    String validateCreateRequest(ProcedureCreateRequest request) {
        if (request == null) {
            return "La información del tipo de prueba es obligatoria.";
        }
        return validateFields(request.name(), request.type(),
                request.estimatedDuration(), request.priorPreparation());
    }

    String validateUpdateRequest(ProcedureUpdateRequest request) {
        if (request == null) {
            return "La información de actualización es obligatoria.";
        }
        return validateFields(request.name(), request.type(),
                request.estimatedDuration(), request.priorPreparation());
    }

    private String validateFields(String name,
                                  String type,
                                  Integer estimatedDuration,
                                  String priorPreparation) {
        String trimmedName = name != null ? name.trim() : "";
        if (trimmedName.isEmpty()) {
            return "La denominación es obligatoria.";
        }
        if (trimmedName.length() < NAME_MIN_LENGTH || trimmedName.length() > NAME_MAX_LENGTH) {
            return "La denominación debe tener entre " + NAME_MIN_LENGTH + " y "
                    + NAME_MAX_LENGTH + " caracteres.";
        }

        String trimmedType = type != null ? type.trim() : "";
        if (trimmedType.isEmpty()) {
            return "Debe indicar una modalidad.";
        }
        if (trimmedType.length() > MODALITY_MAX_LENGTH) {
            return "La modalidad no puede superar los " + MODALITY_MAX_LENGTH + " caracteres.";
        }

        if (estimatedDuration == null) {
            return "La duración estimada es obligatoria.";
        }
        if (estimatedDuration < DURATION_MIN_MINUTES || estimatedDuration > DURATION_MAX_MINUTES) {
            return "La duración estimada debe estar entre " + DURATION_MIN_MINUTES + " y "
                    + DURATION_MAX_MINUTES + " minutos.";
        }

        if (priorPreparation != null && priorPreparation.length() > PREPARATION_MAX_LENGTH) {
            return "Los requisitos de preparación no pueden superar los "
                    + PREPARATION_MAX_LENGTH + " caracteres.";
        }

        return null;
    }

    private void handleApiError(ProcedureApiException ex) {
        String message = ex.getMessage();
        switch (ex.kind()) {
            case VALIDATION_ERROR -> view.showErrorMessage(
                    message != null ? message : "Datos del tipo de prueba no válidos (HTTP 400).");
            case UNAUTHORIZED -> view.showErrorMessage(
                    "Sesión no válida o expirada. Por favor, vuelva a iniciar sesión.");
            case FORBIDDEN -> {
                readOnly = true;
                view.setReadOnly(true);
                view.showErrorMessage(
                        "Acceso denegado: se requieren privilegios de Administrador para modificar el catálogo de tipos de prueba.");
            }
            case NOT_FOUND -> view.showErrorMessage(
                    message != null ? message : "El tipo de prueba no existe en el servidor.");
            case CONFLICT -> view.showErrorMessage(
                    message != null
                            ? message
                            : "Conflicto: ya existe un tipo de prueba con esa denominación y modalidad.");
            case SERVER_ERROR -> view.showErrorMessage(
                    "Error interno del servidor. Inténtelo más tarde.");
            case CONNECTIVITY_ERROR -> view.showErrorMessage(
                    "No se pudo conectar con el servidor: " + message);
            default -> view.showErrorMessage(
                    "Error en la operación (" + ex.statusCode() + "): " + message);
        }
    }

    private String requireSessionToken() {
        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().token() == null || session.get().token().isBlank()) {
            view.showErrorMessage("No hay una sesión activa con token JWT. Inicie sesión de nuevo.");
            return null;
        }
        return session.get().token();
    }

    private boolean resolveReadOnly() {
        return tokenStore.load()
                .map(session -> resolveUserRole(session.role()) != UserRole.ADMIN)
                .orElse(true);
    }

    private UserRole resolveUserRole(String role) {
        if (role == null) {
            return UserRole.UNKNOWN;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        return UserRole.from(normalized);
    }
}
