package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentFormInput;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.AppointmentAssignView;

import javax.swing.SwingUtilities;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Controlador Humble View para la asignación de citas (CU-ADM-04).
 * Valida la entrada, ejecuta la llamada HTTP en segundo plano y actualiza la vista en UI.
 */
public class AppointmentAssignController {

    static final int MAX_NOTES_LENGTH = 500;
    static final LocalTime OPERATING_START = LocalTime.of(8, 0);
    static final LocalTime OPERATING_END = LocalTime.of(20, 0);

    private static final DateTimeFormatter REQUEST_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final AppointmentAssignView view;
    private final AppointmentApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;
    private final Clock clock;

    public AppointmentAssignController(AppointmentAssignView view,
                                       AppointmentApiClient apiClient,
                                       TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "appointment-controller-worker");
                    t.setDaemon(true);
                    return t;
                }),
                SwingUtilities::invokeLater,
                Clock.systemDefaultZone());
    }

    public AppointmentAssignController(AppointmentAssignView view,
                                       AppointmentApiClient apiClient,
                                       TokenStore tokenStore,
                                       Executor asyncExecutor,
                                       Executor uiExecutor,
                                       Clock clock) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void assignAppointment(AppointmentFormInput input) {
        ValidationResult validation = validateAppointment(input);
        if (!validation.valid()) {
            view.showValidationError(String.join(" ", validation.errors()));
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        AppointmentCreateRequestDTO request = toRequest(input);
        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                AppointmentResponseDTO response = apiClient.assignAppointment(request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccess(response);
                });
            } catch (AppointmentApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al asignar la cita: " + ex.getMessage());
                });
            }
        });
    }

    public ValidationResult validateAppointment(AppointmentFormInput input) {
        List<String> errors = new ArrayList<>();
        if (input == null) {
            errors.add("Los datos de la cita son obligatorios.");
            return new ValidationResult(false, errors);
        }

        validatePositiveId(input.prescriptionId(), "prescripción", errors);
        validatePositiveId(input.roomId(), "sala", errors);
        validateScheduledStart(input.scheduledStart(), errors);
        validateNotes(input.notes(), errors);

        return new ValidationResult(errors.isEmpty(), errors);
    }

    /**
     * Calcula el fin previsto a partir del inicio indicado. El servidor confirma
     * el valor definitivo en {@code scheduledEnd}, pero este cálculo permite
     * anticipar la duración estándar de la cita en la vista.
     */
    public Optional<LocalDateTime> estimateScheduledEnd(String scheduledStart, int durationMinutes) {
        LocalDateTime start = parseScheduledStart(scheduledStart);
        if (start == null || durationMinutes <= 0) {
            return Optional.empty();
        }
        return Optional.of(start.plusMinutes(durationMinutes));
    }

    private void validatePositiveId(String value, String fieldLabel, List<String> errors) {
        if (value == null || value.trim().isEmpty()) {
            errors.add("El identificador de " + fieldLabel + " es obligatorio.");
            return;
        }
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed <= 0) {
                errors.add("El identificador de " + fieldLabel + " debe ser un entero mayor que 0.");
            }
        } catch (NumberFormatException ex) {
            errors.add("El identificador de " + fieldLabel + " debe ser un entero mayor que 0.");
        }
    }

    private void validateScheduledStart(String value, List<String> errors) {
        LocalDateTime start = parseScheduledStart(value);
        if (start == null) {
            errors.add("Indique una fecha y hora de inicio válidas (formato AAAA-MM-DDTHH:mm:ss).");
            return;
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            errors.add("La fecha y hora de inicio deben ser futuras.");
            return;
        }

        DayOfWeek day = start.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            errors.add("La franja operativa de admisión es de lunes a viernes.");
        }

        LocalTime time = start.toLocalTime();
        if (time.isBefore(OPERATING_START) || !time.isBefore(OPERATING_END)) {
            errors.add("La hora de inicio debe estar dentro de la franja operativa de 08:00 a 20:00.");
        }
    }

    private void validateNotes(String notes, List<String> errors) {
        String normalized = normalizeNotes(notes);
        if (normalized != null && normalized.length() > MAX_NOTES_LENGTH) {
            errors.add("Las notas no pueden superar los 500 caracteres.");
        }
    }

    private LocalDateTime parseScheduledStart(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private AppointmentCreateRequestDTO toRequest(AppointmentFormInput input) {
        LocalDateTime start = LocalDateTime.parse(
                input.scheduledStart().trim(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new AppointmentCreateRequestDTO(
                Long.parseLong(input.prescriptionId().trim()),
                Long.parseLong(input.roomId().trim()),
                start.format(REQUEST_FORMATTER),
                normalizeNotes(input.notes()));
    }

    private String normalizeNotes(String notes) {
        if (notes == null) {
            return null;
        }
        String trimmed = notes.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void handleApiError(AppointmentApiException ex) {
        String message = ex.getMessage();
        switch (ex.kind()) {
            case VALIDATION_ERROR -> view.showError(
                    message != null ? message
                            : "Los datos de la cita no son válidos o la franja horaria está fuera del horario operativo.");
            case UNAUTHORIZED -> view.showError(
                    "La sesión ha expirado o no es válida. Inicie sesión de nuevo.");
            case FORBIDDEN -> view.showError(
                    "No dispone de permisos para asignar citas. Se requiere el rol ADMISSION o ADMIN.");
            case NOT_FOUND -> view.showError(
                    "La prescripción o la sala indicada no existe o no está operativa.");
            case CONFLICT -> view.showError(
                    "No se ha podido asignar la cita: la prescripción ya está citada, la sala no es compatible o el horario se solapa con otra cita.");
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
