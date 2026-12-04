package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;

/**
 * Contrato de servicio para la creación de prescripciones diagnósticas (CU-MED-01).
 */
public interface IPrescriptionService {

    PrescriptionResponseDTO createPrescription(PrescriptionCreateRequestDTO request, String doctorUsername);
}
