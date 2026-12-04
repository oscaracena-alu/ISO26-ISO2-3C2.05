package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;

/**
 * Puerto de integración con HCE/HIS para notificar nuevas prescripciones (CU-MED-01, RES-12).
 */
public interface IHceIntegrationPort {

    void notifyPrescriptionCreated(PrescriptionResponseDTO prescription);
}
