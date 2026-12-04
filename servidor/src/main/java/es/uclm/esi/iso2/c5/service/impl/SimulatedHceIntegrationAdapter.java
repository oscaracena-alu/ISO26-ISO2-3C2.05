package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.service.IHceIntegrationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Adaptador simulado de integración HCE/HIS (D-013, RES-12).
 */
@Component
public class SimulatedHceIntegrationAdapter implements IHceIntegrationPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(SimulatedHceIntegrationAdapter.class);

    @Override
    public void notifyPrescriptionCreated(PrescriptionResponseDTO prescription) {
        LOGGER.info("Simulated HCE/HIS notification for prescription id={}", prescription.getId());
    }
}
