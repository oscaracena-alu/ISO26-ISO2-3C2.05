package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;

/**
 * Interfaz Humble View para la prescripción diagnóstica (CU-MED-01).
 * La implementación Swing debe ser pasiva y sin lógica de negocio.
 */
public interface PrescriptionView {

    void setLoading(boolean state);

    void showValidationError(String message);

    void showSuccess(PrescriptionResponseDTO response);

    void showError(String message);
}
