package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Contrato de la frontera de presentación del alta de pacientes (CU-ADM-01).
 *
 * Permite al controlador trabajar sin depender de Swing y sustituir la vista
 * por una implementación falsa en las pruebas. Todos los métodos se invocan en
 * el Event Dispatch Thread.
 */
public interface PatientRegistrationView {

    /** Clave de {@link #showErrors(Map)} para un error que no pertenece a ningún campo. */
    String GENERAL_ERROR = "general";

    /** Prepara el formulario (por ejemplo, foco inicial). La ventana la muestra el navegador. */
    void render();

    /** Registra el manejador que recibe el formulario al pulsar «Registrar paciente». */
    void onSubmit(Consumer<CreatePatientRequest> handler);

    /**
     * Muestra errores de validación.
     *
     * @param errors mensajes indexados por nombre de campo
     *               ({@code CreatePatientRequest.FIELD_*}) o por {@link #GENERAL_ERROR}
     */
    void showErrors(Map<String, String> errors);

    /** Avisa de que ya existe un paciente con ese DNI o SIP (HTTP 409). */
    void showDuplicateWarning(String message);

    /** Confirma el alta y reinicia el formulario. */
    void showSuccess();

    /** Activa o desactiva el estado de «registrando...». */
    void setLoading(boolean loading);
}
