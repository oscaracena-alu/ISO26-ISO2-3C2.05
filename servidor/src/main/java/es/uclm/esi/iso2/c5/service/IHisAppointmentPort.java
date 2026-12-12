package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;

/**
 * Puerto de integración con el sistema hospitalario externo (HIS) para citas (RES-12).
 */
public interface IHisAppointmentPort {

    /**
     * Notifica al HIS que una cita ha sido programada.
     *
     * <p>La notificación es <em>best-effort</em>: un fallo del HIS no revierte la cita.</p>
     *
     * @param appointment cita programada
     */
    void notifyAppointmentScheduled(AppointmentResponseDTO appointment);
}
