package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PrescriptionApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PrescriptionApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.PrescriptionView;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Controlador Humble View para la prescripción diagnóstica (CU-MED-01).
 * Valida la entrada, ejecuta la llamada HTTP en segundo plano y actualiza la vista en UI.
 */
public class PrescriptionController {

    private static final int CLINICAL_DATA_MIN = 10;
    private static final int CLINICAL_DATA_MAX = 2000;
    private static final int JUSTIFICATION_MIN = 10;
    private static final int JUSTIFICATION_MAX = 2000;
    private static final int OBSERVATIONS_MAX = 1000;
    private static final Set<String> VALID_PRIORITIES = Set.of("URGENT", "PREFERENT", "NORMAL");

    private final PrescriptionView view;
    private final PrescriptionApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;

    public PrescriptionController(PrescriptionView view,
                                  PrescriptionApiClient apiClient,
                                  TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "prescription-controller-worker");
                    t.setDaemon(true);
                    return t;
                }),
                SwingUtilities::invokeLater);
    }

    public PrescriptionController(PrescriptionView view,
                                  PrescriptionApiClient apiClient,
                                  TokenStore tokenStore,
                                  Executor asyncExecutor,
                                  Executor uiExecutor) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
    }

    public void submitPrescription(PrescriptionFormInput input) {
        ValidationResult validation = validatePrescription(input);
        if (!validation.valid()) {
            view.showValidationError(String.join(" ", validation.errors()));
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        PrescriptionCreateRequestDTO request = toRequest(input);
        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                PrescriptionResponseDTO response = apiClient.createPrescription(request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccess(response);
                });
            } catch (PrescriptionApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al crear la prescripción: " + ex.getMessage());
                });
            }
        });
    }

    public ValidationResult validatePrescription(PrescriptionFormInput input) {
        List<String> errors = new ArrayList<>();
        if (input == null) {
            errors.add("Los datos de la prescripción son obligatorios.");
            return new ValidationResult(false, errors);
        }

        validatePositiveId(input.patientId(), "paciente", errors);
        validatePositiveId(input.testTypeId(), "tipo de prueba", errors);
        validatePriority(input.priority(), errors);
        validateRequiredLength(input.clinicalData(), "Los datos clínicos", CLINICAL_DATA_MIN, CLINICAL_DATA_MAX, errors);
        validateRequiredLength(input.medicalJustification(), "La justificación médica", JUSTIFICATION_MIN, JUSTIFICATION_MAX, errors);
        validateObservations(input.observations(), errors);

        return new ValidationResult(errors.isEmpty(), errors);
    }

    private void validatePositiveId(String value, String fieldLabel, List<String> errors) {
        if (value == null || value.trim().isEmpty()) {
            errors.add("El identificador de " + fieldLabel + " es obligatorio.");
            return;
        }
        String trimmed = value.trim();
        try {
            long parsed = Long.parseLong(trimmed);
            if (parsed <= 0) {
                errors.add("El identificador de " + fieldLabel + " debe ser un entero mayor que 0.");
            }
        } catch (NumberFormatException ex) {
            errors.add("El identificador de " + fieldLabel + " debe ser un entero mayor que 0.");
        }
    }

    private void validatePriority(String priority, List<String> errors) {
        if (priority == null || priority.trim().isEmpty()) {
            errors.add("La prioridad es obligatoria.");
            return;
        }
        if (!VALID_PRIORITIES.contains(priority.trim())) {
            errors.add("La prioridad debe ser URGENT, PREFERENT o NORMAL.");
        }
    }

    private void validateRequiredLength(String value, String fieldLabel, int min, int max, List<String> errors) {
        if (value == null || value.trim().isEmpty()) {
            errors.add(fieldLabel + " son obligatorios.");
            return;
        }
        int length = value.length();
        if (length < min || length > max) {
            errors.add(fieldLabel + " deben tener entre " + min + " y " + max + " caracteres.");
        }
    }

    private void validateObservations(String observations, List<String> errors) {
        if (observations != null && observations.length() > OBSERVATIONS_MAX) {
            errors.add("Las observaciones no pueden superar los " + OBSERVATIONS_MAX + " caracteres.");
        }
    }

    private PrescriptionCreateRequestDTO toRequest(PrescriptionFormInput input) {
        return new PrescriptionCreateRequestDTO(
                Long.parseLong(input.patientId().trim()),
                Long.parseLong(input.testTypeId().trim()),
                input.priority().trim(),
                input.clinicalData(),
                input.medicalJustification(),
                normalizeObservations(input.observations()));
    }

    private String normalizeObservations(String observations) {
        if (observations == null) {
            return null;
        }
        return observations.isEmpty() ? null : observations;
    }

    private void handleApiError(PrescriptionApiException ex) {
        String message = ex.getMessage();
        switch (ex.kind()) {
            case VALIDATION_ERROR -> view.showError(
                    message != null ? message : "Los datos de la prescripción no son válidos.");
            case UNAUTHORIZED -> view.showError(
                    "La sesión ha expirado o no es válida. Inicie sesión de nuevo.");
            case FORBIDDEN -> view.showError(
                    "No dispone de permisos para crear prescripciones diagnósticas.");
            case NOT_FOUND -> view.showError(
                    "El paciente o el tipo de prueba indicados no existen.");
            case SERVER_ERROR -> view.showError(
                    "Error interno del servidor. Inténtelo más tarde.");
            case CONNECTIVITY_ERROR -> view.showError(
                    "No se pudo conectar con el servidor: " + message);
            default -> view.showError(
                    "Error en la operación (" + ex.statusCode() + "): " + message);
        }
    }

    private String requireSessionToken() {
        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().token() == null || session.get().token().isBlank()) {
            view.showError("No hay una sesión activa con token JWT. Inicie sesión de nuevo.");
            return null;
        }
        return session.get().token();
    }

    public record ValidationResult(boolean valid, List<String> errors) {
        public ValidationResult {
            errors = errors == null ? List.of() : List.copyOf(errors);
        }
    }
}
