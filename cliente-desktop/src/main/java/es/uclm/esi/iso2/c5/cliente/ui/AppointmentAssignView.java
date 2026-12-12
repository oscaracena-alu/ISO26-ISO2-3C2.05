package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

/**
 * Interfaz Humble View para la asignación de citas (CU-ADM-04).
 * La implementación Swing debe ser pasiva y sin lógica de negocio.
 */
public interface AppointmentAssignView {

    void setLoading(boolean state);

    void showValidationError(String message);

    void showSuccess(AppointmentResponseDTO response);

    void showError(String message);
}
