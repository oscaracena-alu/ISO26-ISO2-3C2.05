package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.ImagingApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ImagingApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.ImagingViewerView;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Controlador Humble View para consultar informes e imágenes DICOM (CU-MED-07, D-030).
 *
 * La validación de parámetros y la comprobación de sesión se realizan antes de
 * cualquier llamada de red. Las peticiones se ejecutan en {@code asyncExecutor}
 * y las actualizaciones de la vista en {@code uiExecutor}.
 */
public class ImagingViewerController {

    private static final int MAX_STUDY_UID_LENGTH = 128;
    private static final String NO_SESSION_MESSAGE =
            "No hay una sesión autenticada activa. Inicie sesión de nuevo.";

    private final ImagingViewerView view;
    private final ImagingApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;

    public ImagingViewerController(ImagingViewerView view,
                                   ImagingApiClient apiClient,
                                   TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread thread = new Thread(r, "imaging-viewer-worker");
                    thread.setDaemon(true);
                    return thread;
                }),
                SwingUtilities::invokeLater);
    }

    public ImagingViewerController(ImagingViewerView view,
                                   ImagingApiClient apiClient,
                                   TokenStore tokenStore,
                                   Executor asyncExecutor,
                                   Executor uiExecutor) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
    }

    /**
     * Carga el listado de estudios e informes de un paciente.
     */
    public void loadPatientStudies(String patientIdInput) {
        ValidationResult validation = validatePatientId(patientIdInput);
        if (!validation.valid()) {
            view.showValidationError(String.join(" ", validation.errors()));
            return;
        }

        if (!hasActiveSession()) {
            view.showError(NO_SESSION_MESSAGE);
            return;
        }

        Long patientId = Long.parseLong(patientIdInput.trim());
        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                List<ImagingStudySummaryDTO> studies = apiClient.getPatientImagingStudies(patientId);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.displayStudies(studies == null ? List.of() : studies);
                });
            } catch (ImagingApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError(ex.getMessage());
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al consultar los estudios del paciente.");
                });
            }
        });
    }

    /**
     * Carga el detalle DICOM y el informe de un estudio.
     */
    public void loadDicomStudy(String studyUid) {
        ValidationResult validation = validateStudyUid(studyUid);
        if (!validation.valid()) {
            view.showValidationError(String.join(" ", validation.errors()));
            return;
        }

        if (!hasActiveSession()) {
            view.showError(NO_SESSION_MESSAGE);
            return;
        }

        String normalizedUid = studyUid.trim();
        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                DicomStudyDetailDTO detail = apiClient.getDicomStudyDetail(normalizedUid);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.displayDicomStudy(detail);
                });
            } catch (ImagingApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError(ex.getMessage());
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al consultar el estudio DICOM.");
                });
            }
        });
    }

    public ValidationResult validatePatientId(String patientIdInput) {
        List<String> errors = new ArrayList<>();
        String value = patientIdInput == null ? "" : patientIdInput.trim();

        if (value.isEmpty()) {
            errors.add("El ID de paciente es obligatorio.");
        } else {
            try {
                long patientId = Long.parseLong(value);
                if (patientId <= 0) {
                    errors.add("El ID de paciente debe ser un entero positivo.");
                }
            } catch (NumberFormatException ex) {
                errors.add("El ID de paciente debe ser numérico.");
            }
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }

    public ValidationResult validateStudyUid(String studyUid) {
        List<String> errors = new ArrayList<>();
        String value = studyUid == null ? "" : studyUid.trim();

        if (value.isEmpty()) {
            errors.add("El UID de estudio DICOM es obligatorio.");
        } else if (value.length() > MAX_STUDY_UID_LENGTH) {
            errors.add("El UID de estudio DICOM no puede superar los 128 caracteres.");
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }

    private boolean hasActiveSession() {
        Optional<SessionToken> session = tokenStore.load();
        return session.isPresent()
                && session.get().token() != null
                && !session.get().token().isBlank();
    }

    public record ValidationResult(boolean valid, List<String> errors) {
    }
}
