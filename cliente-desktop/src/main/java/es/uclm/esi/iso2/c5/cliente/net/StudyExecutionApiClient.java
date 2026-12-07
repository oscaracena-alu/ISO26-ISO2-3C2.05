package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;

/**
 * Contrato del cliente HTTP para registrar la realización de pruebas e incidencias (CU-MED-05).
 */
public interface StudyExecutionApiClient {

    StudyExecutionResponseDTO recordExecution(Long appointmentId, StudyExecutionRequestDTO request, String token)
            throws StudyExecutionApiException;
}
