package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;

/**
 * Contrato del cliente de la API de pacientes consumido por el controlador.
 *
 * Permite sustituir el acceso HTTP por una implementación en memoria en las
 * pruebas del controlador.
 */
public interface PatientApiClient {

    /**
     * Da de alta un paciente ({@code POST /api/v1/patients}).
     *
     * @param request     datos del paciente
     * @param bearerToken JWT de la sesión actual (se envía como {@code Authorization: Bearer})
     * @return el paciente creado
     * @throws PatientApiException si el servidor rechaza la petición o no es alcanzable
     */
    PatientResponse createPatient(CreatePatientRequest request, String bearerToken)
            throws PatientApiException;
}
