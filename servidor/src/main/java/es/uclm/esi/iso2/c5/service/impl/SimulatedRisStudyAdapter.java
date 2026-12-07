package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.service.IRisStudyPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación simulada del puerto RIS para registro de estudios realizados (RES-12).
 */
@Component
public class SimulatedRisStudyAdapter implements IRisStudyPort {

    private static final Logger log = LoggerFactory.getLogger(SimulatedRisStudyAdapter.class);

    @Override
    public void registerStudyExecution(StudyExecutionResponseDTO execution) {
        log.info("RIS simulado: estudio {} registrado para cita {} (prescripción {}, estado {}, incidencias={})",
                execution.getDicomStudyUid(),
                execution.getAppointmentId(),
                execution.getPrescriptionId(),
                execution.getStatus(),
                execution.isHasIncidents());
    }
}
