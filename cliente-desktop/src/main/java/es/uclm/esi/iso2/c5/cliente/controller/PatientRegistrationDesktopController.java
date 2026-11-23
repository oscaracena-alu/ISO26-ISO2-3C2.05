package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.Gender;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiException;
import es.uclm.esi.iso2.c5.cliente.ui.PatientRegistrationView;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Controlador del alta de pacientes en el cliente de escritorio (CU-ADM-01).
 *
 * Implementa las responsabilidades de {@code PatientRegistrationDesktopController}
 * del diagrama de clases de diseño: {@link #submit(CreatePatientRequest)} valida
 * el formulario en local, llama a la API en segundo plano con el token de la
 * sesión y traduce el resultado a la vista ({@code showErrors}, {@code showSuccess}
 * o aviso de duplicado). Las respuestas se entregan siempre en el hilo de la UI.
 *
 * La validación local es solo una ayuda inmediata al usuario: la autoridad es el
 * servidor, cuyos errores por campo (HTTP 400) también se muestran en el formulario.
 */
public class PatientRegistrationDesktopController {

    static final String MSG_DNI_REQUIRED = "El DNI es obligatorio.";
    static final String MSG_DNI_INVALID =
            "El DNI no tiene un formato válido (8 dígitos y una letra, o NIE).";
    static final String MSG_SIP_REQUIRED = "El SIP es obligatorio.";
    static final String MSG_FIRST_NAME_REQUIRED = "El nombre es obligatorio.";
    static final String MSG_LAST_NAME_REQUIRED = "Los apellidos son obligatorios.";
    static final String MSG_BIRTH_DATE_REQUIRED = "La fecha de nacimiento es obligatoria.";
    static final String MSG_BIRTH_DATE_INVALID =
            "La fecha de nacimiento debe ser una fecha real con el formato AAAA-MM-DD.";
    static final String MSG_BIRTH_DATE_FUTURE = "La fecha de nacimiento debe ser anterior a hoy.";
    static final String MSG_GENDER_REQUIRED = "Seleccione un género.";
    static final String MSG_PHONE_INVALID = "El teléfono no tiene un formato válido.";
    static final String MSG_EMAIL_INVALID = "El correo electrónico no tiene un formato válido.";

    static final String MSG_DUPLICATE =
            "Ya existe un paciente registrado con ese DNI o SIP.";
    static final String MSG_SESSION_EXPIRED =
            "La sesión ha caducado. Cierre sesión y vuelva a iniciarla.";
    static final String MSG_UNAUTHORIZED =
            "Su sesión no es válida o ha caducado. Cierre sesión y vuelva a iniciarla.";
    static final String MSG_FORBIDDEN = "No tiene permisos para dar de alta pacientes.";
    static final String MSG_SERVER_ERROR =
            "Error en el servidor al registrar el paciente. Inténtelo de nuevo más tarde.";
    static final String MSG_CONNECTIVITY =
            "Error de conectividad: No es posible conectar con el servidor hospitalario.";
    static final String MSG_UNEXPECTED_RESPONSE =
            "Respuesta inesperada del servidor. Compruebe si el paciente ya figura "
                    + "registrado antes de volver a intentarlo.";
    static final String MSG_INVALID_DATA = "Los datos del paciente no son válidos.";
    static final String MSG_UNEXPECTED_CLIENT =
            "Se produjo un error inesperado. Inténtelo de nuevo.";

    private static final Pattern DNI_PATTERN =
            Pattern.compile("^([0-9]{8}|[XYZ][0-9]{7})[A-Z]$");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9][0-9 ]{7,17}$");

    private final PatientRegistrationView view;
    private final PatientApiClient patientApiClient;
    private final SessionToken session;
    private final Executor backgroundExecutor;
    private final Consumer<Runnable> uiDispatcher;

    public PatientRegistrationDesktopController(PatientRegistrationView view,
                                                PatientApiClient patientApiClient,
                                                SessionToken session) {
        this(view,
                patientApiClient,
                session,
                newDaemonExecutor(),
                SwingUtilities::invokeLater);
    }

    /**
     * Constructor con inyección de ejecutores para pruebas deterministas.
     */
    public PatientRegistrationDesktopController(PatientRegistrationView view,
                                                PatientApiClient patientApiClient,
                                                SessionToken session,
                                                Executor backgroundExecutor,
                                                Consumer<Runnable> uiDispatcher) {
        this.view = Objects.requireNonNull(view, "view");
        this.patientApiClient = Objects.requireNonNull(patientApiClient, "patientApiClient");
        this.session = Objects.requireNonNull(session, "session");
        this.backgroundExecutor = Objects.requireNonNull(backgroundExecutor, "backgroundExecutor");
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher, "uiDispatcher");
    }

    /**
     * Enlaza el controlador con la vista y la muestra.
     */
    public void init() {
        view.onSubmit(this::submit);
        view.render();
    }

    /**
     * Flujo principal de CU-ADM-01: valida los datos y, si son correctos, solicita
     * el alta al servidor sin bloquear el hilo de la interfaz.
     */
    public void submit(CreatePatientRequest form) {
        Objects.requireNonNull(form, "form");

        CreatePatientRequest request = normalize(form);
        Map<String, String> errors = validateData(request);

        if (!errors.isEmpty()) {
            view.showErrors(errors);
        } else if (session.isExpired()) {
            view.showErrors(generalError(MSG_SESSION_EXPIRED));
        } else {
            view.setLoading(true);
            try {
                backgroundExecutor.execute(() -> register(request));
            } catch (RejectedExecutionException ex) {
                view.setLoading(false);
                view.showErrors(generalError(MSG_UNEXPECTED_CLIENT));
            }
        }
    }

    // ------------------------------------------------------------------
    // Llamada a la API y traducción del resultado
    // ------------------------------------------------------------------

    private void register(CreatePatientRequest request) {
        try {
            patientApiClient.createPatient(request, session.token());
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                view.showSuccess();
            });
        } catch (PatientApiException ex) {
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                showApiError(ex);
            });
        } catch (RuntimeException ex) {
            uiDispatcher.accept(() -> {
                view.setLoading(false);
                view.showErrors(generalError(MSG_UNEXPECTED_CLIENT));
            });
        }
    }

    private void showApiError(PatientApiException ex) {
        switch (ex.getKind()) {
            case VALIDATION_ERROR -> view.showErrors(serverValidationErrors(ex));
            case DUPLICATE_PATIENT -> view.showDuplicateWarning(MSG_DUPLICATE);
            case UNAUTHORIZED -> view.showErrors(generalError(MSG_UNAUTHORIZED));
            case FORBIDDEN -> view.showErrors(generalError(MSG_FORBIDDEN));
            case SERVER_ERROR -> view.showErrors(generalError(MSG_SERVER_ERROR));
            case CONNECTIVITY_ERROR -> view.showErrors(generalError(MSG_CONNECTIVITY));
            case UNEXPECTED_RESPONSE -> view.showErrors(generalError(MSG_UNEXPECTED_RESPONSE));
        }
    }

    private Map<String, String> serverValidationErrors(PatientApiException ex) {
        Map<String, String> errors;

        if (ex.getFieldErrors().isEmpty()) {
            String message = ex.getMessage() == null || ex.getMessage().isBlank()
                    ? MSG_INVALID_DATA
                    : ex.getMessage();
            errors = generalError(message);
        } else {
            errors = ex.getFieldErrors();
        }

        return errors;
    }

    private static Map<String, String> generalError(String message) {
        return Map.of(PatientRegistrationView.GENERAL_ERROR, message);
    }

    // ------------------------------------------------------------------
    // Normalización y validación local
    // ------------------------------------------------------------------

    /**
     * Recorta los espacios, pone el DNI en mayúsculas y convierte en {@code null}
     * los campos opcionales vacíos (así no se envían al servidor).
     */
    private static CreatePatientRequest normalize(CreatePatientRequest form) {
        return new CreatePatientRequest(
                clean(form.dni()).toUpperCase(Locale.ROOT),
                clean(form.sip()),
                clean(form.firstName()),
                clean(form.lastName()),
                clean(form.birthDate()),
                clean(form.gender()),
                nullIfBlank(form.phone()),
                nullIfBlank(form.email()),
                nullIfBlank(form.address()));
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static String nullIfBlank(String value) {
        String cleaned = clean(value);
        return cleaned.isEmpty() ? null : cleaned;
    }

    /**
     * Valida el formulario ya normalizado (paso {@code validateData()} del
     * diagrama de secuencia). Devuelve los errores por campo, en el orden del
     * formulario; vacío si todo es correcto.
     */
    Map<String, String> validateData(CreatePatientRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();

        validateDni(request.dni(), errors);
        validateRequired(request.sip(), CreatePatientRequest.FIELD_SIP, MSG_SIP_REQUIRED, errors);
        validateRequired(request.firstName(), CreatePatientRequest.FIELD_FIRST_NAME,
                MSG_FIRST_NAME_REQUIRED, errors);
        validateRequired(request.lastName(), CreatePatientRequest.FIELD_LAST_NAME,
                MSG_LAST_NAME_REQUIRED, errors);
        validateBirthDate(request.birthDate(), errors);
        validateGender(request.gender(), errors);
        validateOptional(request.phone(), PHONE_PATTERN, CreatePatientRequest.FIELD_PHONE,
                MSG_PHONE_INVALID, errors);
        validateOptional(request.email(), EMAIL_PATTERN, CreatePatientRequest.FIELD_EMAIL,
                MSG_EMAIL_INVALID, errors);

        return errors;
    }

    private static void validateRequired(String value, String field, String message,
                                         Map<String, String> errors) {
        if (value.isEmpty()) {
            errors.put(field, message);
        }
    }

    private static void validateDni(String dni, Map<String, String> errors) {
        if (dni.isEmpty()) {
            errors.put(CreatePatientRequest.FIELD_DNI, MSG_DNI_REQUIRED);
        } else if (!DNI_PATTERN.matcher(dni).matches()) {
            errors.put(CreatePatientRequest.FIELD_DNI, MSG_DNI_INVALID);
        }
    }

    private static void validateBirthDate(String birthDate, Map<String, String> errors) {
        if (birthDate.isEmpty()) {
            errors.put(CreatePatientRequest.FIELD_BIRTH_DATE, MSG_BIRTH_DATE_REQUIRED);
        } else {
            LocalDate parsed = parseDate(birthDate);
            if (parsed == null) {
                errors.put(CreatePatientRequest.FIELD_BIRTH_DATE, MSG_BIRTH_DATE_INVALID);
            } else if (!parsed.isBefore(LocalDate.now())) {
                errors.put(CreatePatientRequest.FIELD_BIRTH_DATE, MSG_BIRTH_DATE_FUTURE);
            }
        }
    }

    private static LocalDate parseDate(String text) {
        LocalDate parsed;

        try {
            parsed = LocalDate.parse(text);
        } catch (DateTimeParseException ex) {
            parsed = null;
        }

        return parsed;
    }

    private static void validateGender(String gender, Map<String, String> errors) {
        boolean known = Arrays.stream(Gender.values())
                .anyMatch(candidate -> candidate.code().equals(gender));

        if (!known) {
            errors.put(CreatePatientRequest.FIELD_GENDER, MSG_GENDER_REQUIRED);
        }
    }

    private static void validateOptional(String value, Pattern pattern, String field,
                                         String message, Map<String, String> errors) {
        if (value != null && !pattern.matcher(value).matches()) {
            errors.put(field, message);
        }
    }

    // ------------------------------------------------------------------

    private static Executor newDaemonExecutor() {
        return Executors.newSingleThreadExecutor(
                PatientRegistrationDesktopController::daemonThread);
    }

    private static Thread daemonThread(Runnable runnable) {
        Thread thread = new Thread(runnable, "patient-registration-worker");
        thread.setDaemon(true);
        return thread;
    }
}
