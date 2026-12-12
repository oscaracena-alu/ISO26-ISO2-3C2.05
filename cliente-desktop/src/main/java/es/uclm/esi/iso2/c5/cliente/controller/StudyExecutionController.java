package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.cliente.net.StudyExecutionApiClient;
import es.uclm.esi.iso2.c5.cliente.net.StudyExecutionApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.StudyExecutionView;

import javax.swing.SwingUtilities;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Controlador Humble View para registrar la realización técnica de pruebas e incidencias (CU-MED-05, D-030).
 */
public class StudyExecutionController {

    private static final int MAX_DICOM_UID_LENGTH = 128;
    private static final int MAX_TEXT_LENGTH = 2000;

    private final StudyExecutionView view;
    private final StudyExecutionApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;

    public StudyExecutionController(StudyExecutionView view,
                                    StudyExecutionApiClient apiClient,
                                    TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "study-execution-worker");
                    t.setDaemon(true);
                    return t;
                }),
                SwingUtilities::invokeLater);
    }

    public StudyExecutionController(StudyExecutionView view,
                                    StudyExecutionApiClient apiClient,
                                    TokenStore tokenStore,
                                    Executor asyncExecutor,
                                    Executor uiExecutor) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
    }

    public void recordExecution(StudyExecutionFormInput input) {
        ValidationResult validation = validate(input);
        if (!validation.valid()) {
            view.showValidationError(String.join(" ", validation.errors()));
            return;
        }

        Optional<SessionToken> sessionOpt = tokenStore.load();
        if (sessionOpt.isEmpty() || sessionOpt.get().token() == null || sessionOpt.get().token().isBlank()) {
            view.showError("No hay una sesión autenticada activa. Inicie sesión de nuevo.");
            return;
        }

        Long appointmentId = Long.parseLong(input.appointmentId().trim());
        String token = sessionOpt.get().token().trim();
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                input.executedAt().trim(),
                input.hasIncidents(),
                normalizeOptional(input.incidentDescription()),
                normalizeOptional(input.technicalNotes()),
                input.dicomStudyUid().trim());

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                StudyExecutionResponseDTO response = apiClient.recordExecution(appointmentId, request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccess(response);
                    view.resetForm();
                });
            } catch (StudyExecutionApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError(ex.getMessage());
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al registrar la realización de la prueba.");
                });
            }
        });
    }

    public ValidationResult validate(StudyExecutionFormInput input) {
        List<String> errors = new ArrayList<>();
        if (input == null) {
            errors.add("Los datos de ejecución son obligatorios.");
            return new ValidationResult(false, errors);
        }

        String appIdStr = input.appointmentId() == null ? "" : input.appointmentId().trim();
        if (appIdStr.isEmpty()) {
            errors.add("El ID de la cita es obligatorio.");
        } else {
            try {
                long appId = Long.parseLong(appIdStr);
                if (appId <= 0) {
                    errors.add("El ID de la cita debe ser un entero positivo.");
                }
            } catch (NumberFormatException ex) {
                errors.add("El ID de la cita debe ser numérico.");
            }
        }

        String executedAtStr = input.executedAt() == null ? "" : input.executedAt().trim();
        if (executedAtStr.isEmpty()) {
            errors.add("La fecha y hora de ejecución es obligatoria.");
        } else {
            try {
                LocalDateTime.parse(executedAtStr);
            } catch (DateTimeParseException ex) {
                errors.add("La fecha y hora de ejecución debe tener formato ISO válido (ej. 2026-12-01T10:50).");
            }
        }

        String uid = input.dicomStudyUid() == null ? "" : input.dicomStudyUid().trim();
        if (uid.isEmpty()) {
            errors.add("El UID de estudio DICOM es obligatorio.");
        } else if (uid.length() > MAX_DICOM_UID_LENGTH) {
            errors.add("El UID de estudio DICOM no puede superar los 128 caracteres.");
        }

        String incidentDesc = input.incidentDescription() == null ? "" : input.incidentDescription();
        if (input.hasIncidents()) {
            if (incidentDesc.trim().isEmpty()) {
                errors.add("La descripción de la incidencia es obligatoria cuando hay incidencias.");
            } else if (incidentDesc.length() > MAX_TEXT_LENGTH) {
                errors.add("La descripción de la incidencia no puede superar los 2000 caracteres.");
            }
        } else if (incidentDesc.length() > MAX_TEXT_LENGTH) {
            errors.add("La descripción de la incidencia no puede superar los 2000 caracteres.");
        }

        String notes = input.technicalNotes() == null ? "" : input.technicalNotes();
        if (notes.length() > MAX_TEXT_LENGTH) {
            errors.add("Las notas técnicas no pueden superar los 2000 caracteres.");
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    public record ValidationResult(boolean valid, List<String> errors) {
    }
}
