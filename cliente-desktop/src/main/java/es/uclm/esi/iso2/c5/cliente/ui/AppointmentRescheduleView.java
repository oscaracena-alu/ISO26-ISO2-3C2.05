package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

public interface AppointmentRescheduleView {

    void setLoading(boolean loading);

    void showValidationError(String message);

    void showError(String message);

    void showSuccess(AppointmentResponseDTO updatedAppointment);
}
