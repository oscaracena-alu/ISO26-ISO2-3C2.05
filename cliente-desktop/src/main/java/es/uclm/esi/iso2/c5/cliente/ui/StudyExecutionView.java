package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;

/**
 * Interfaz pasiva (Humble View) para el registro de realización de pruebas e incidencias (CU-MED-05, D-030).
 */
public interface StudyExecutionView {

    void setLoading(boolean loading);

    void showValidationError(String message);

    void showError(String message);

    void showSuccess(StudyExecutionResponseDTO execution);

    void resetForm();
}
