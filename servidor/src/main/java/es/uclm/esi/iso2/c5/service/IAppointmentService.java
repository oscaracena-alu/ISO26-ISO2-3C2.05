package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;

/**
 * Contrato de servicio para la asignación de citas diagnósticas (CU-ADM-04).
 */
public interface IAppointmentService {

    /**
     * Asigna una cita a una prescripción pendiente.
     *
     * @param request       datos de la cita solicitada
     * @param staffUsername usuario de admisión autenticado
     * @return la cita persistida
     */
    AppointmentResponseDTO assignAppointment(AppointmentCreateRequestDTO request, String staffUsername);
}
