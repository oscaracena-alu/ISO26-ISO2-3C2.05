package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;

/**
 * Puerto de integración con el sistema externo RIS para notificar la realización de estudios (CU-MED-05, RES-12).
 */
public interface IRisStudyPort {

    void registerStudyExecution(StudyExecutionResponseDTO execution);
}
