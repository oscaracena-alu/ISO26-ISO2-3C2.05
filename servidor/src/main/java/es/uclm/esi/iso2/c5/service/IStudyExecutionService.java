package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;

/**
 * Contrato de servicio para el registro de realización técnica de pruebas e incidencias (CU-MED-05, D-025).
 */
public interface IStudyExecutionService {

    StudyExecutionResponseDTO recordExecution(Long appointmentId,
                                              StudyExecutionRequestDTO request,
                                              String doctorUsername);
}
