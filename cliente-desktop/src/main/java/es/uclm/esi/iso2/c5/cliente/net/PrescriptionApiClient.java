package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;

/**
 * Contrato del cliente HTTP para la prescripción diagnóstica (CU-MED-01).
 */
public interface PrescriptionApiClient {

    /**
     * Crea una prescripción diagnóstica.
     *
     * @param request datos de la prescripción
     * @param token   JWT Bearer del médico autenticado
     * @return respuesta del servidor
     * @throws PrescriptionApiException si la petición falla
     */
    PrescriptionResponseDTO createPrescription(PrescriptionCreateRequestDTO request, String token)
            throws PrescriptionApiException;
}
