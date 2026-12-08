package es.uclm.esi.iso2.c5.cliente.controller;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiException;
import es.uclm.esi.iso2.c5.cliente.ui.AppointmentRescheduleView;

public class AppointmentRescheduleController {

    public static final int MIN_REASON_LENGTH = 5;
    public static final int MAX_REASON_LENGTH = 500;

    public record RescheduleFormInput(
            String appointmentId,
            String newRoomId,
            String newScheduledStart,
            String reason
    ) {
    }

    private final AppointmentRescheduleView view;
    private final AppointmentApiClient apiClient;
    private final Supplier<String> tokenSupplier;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;
    private final Clock clock;

    public AppointmentRescheduleController(
            AppointmentRescheduleView view,
            AppointmentApiClient apiClient,
            Supplier<String> tokenSupplier,
            Executor asyncExecutor,
            Executor uiExecutor
    ) {
        this(view, apiClient, tokenSupplier, asyncExecutor, uiExecutor, Clock.systemDefaultZone());
    }

    public AppointmentRescheduleController(
            AppointmentRescheduleView view,
            AppointmentApiClient apiClient,
            Supplier<String> tokenSupplier,
            Executor asyncExecutor,
            Executor uiExecutor,
            Clock clock
    ) {
        this.view = Objects.requireNonNull(view, "view must not be null");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient must not be null");
        this.tokenSupplier = Objects.requireNonNull(tokenSupplier, "tokenSupplier must not be null");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor must not be null");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public void rescheduleAppointment(RescheduleFormInput input) {
        if (input == null) {
            view.showValidationError("Los datos del formulario son obligatorios.");
            return;
        }

        Long appointmentId = parsePositiveLong(input.appointmentId());
        if (appointmentId == null) {
            view.showValidationError("El identificador de cita debe ser un número entero mayor que 0.");
            return;
        }

        Long newRoomId = parsePositiveLong(input.newRoomId());
        if (newRoomId == null) {
            view.showValidationError("El identificador de la nueva sala debe ser un número entero mayor que 0.");
            return;
        }

        LocalDateTime parsedStart = parseFutureDateTime(input.newScheduledStart());
        if (parsedStart == null) {
            view.showValidationError("La nueva fecha y hora debe tener formato ISO válido y ser posterior al momento actual.");
            return;
        }

        String normalizedReason = normalizeReason(input.reason());
        if (normalizedReason == null) {
            view.showValidationError("El motivo debe tener entre " + MIN_REASON_LENGTH + " y " + MAX_REASON_LENGTH + " caracteres.");
            return;
        }

        AppointmentRescheduleRequest requestDto = new AppointmentRescheduleRequest(
                newRoomId,
                parsedStart.toString(),
                normalizedReason
        );

        String token = tokenSupplier.get();

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                AppointmentResponseDTO updated = apiClient.rescheduleAppointment(appointmentId, requestDto, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccess(updated);
                });
            } catch (AppointmentApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError(ex.getMessage());
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showError("Error inesperado al reprogramar la cita: " + ex.getMessage());
                });
            }
        });
    }

    private Long parsePositiveLong(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            long value = Long.parseLong(trimmed);
            return value > 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDateTime parseFutureDateTime(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            LocalDateTime dateTime = LocalDateTime.parse(trimmed);
            LocalDateTime now = LocalDateTime.now(clock);
            return dateTime.isAfter(now) ? dateTime : null;
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String normalizeReason(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() < MIN_REASON_LENGTH || trimmed.length() > MAX_REASON_LENGTH) {
            return null;
        }
        return trimmed;
    }
}