package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

/**
 * Contrato del cliente HTTP para la asignación de citas (CU-ADM-04).
 */
public interface AppointmentApiClient {

    /**
     * Asigna una cita a una prescripción pendiente.
     *
     * @param request datos de la cita
     * @param token   JWT Bearer del usuario de admisión autenticado
     * @return respuesta del servidor
     * @throws AppointmentApiException si la petición falla
     */
    AppointmentResponseDTO assignAppointment(AppointmentCreateRequestDTO request, String token)
            throws AppointmentApiException;
}
