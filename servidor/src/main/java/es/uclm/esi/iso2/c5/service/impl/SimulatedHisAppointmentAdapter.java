package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.service.IHisAppointmentPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación simulada del puerto HIS para citas en entornos de desarrollo y pruebas (RES-12).
 */
@Component
public class SimulatedHisAppointmentAdapter implements IHisAppointmentPort {

    private static final Logger log = LoggerFactory.getLogger(SimulatedHisAppointmentAdapter.class);

    @Override
    public void notifyAppointmentScheduled(AppointmentResponseDTO appointment) {
        log.info("HIS simulado: cita {} programada para la prescripción {} en la sala {} ({})",
                appointment.getId(),
                appointment.getPrescriptionId(),
                appointment.getRoomId(),
                appointment.getScheduledStart());
    }
}
