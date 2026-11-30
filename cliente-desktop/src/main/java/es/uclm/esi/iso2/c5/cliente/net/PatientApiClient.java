package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;

import java.util.List;

/**
 * Contrato del cliente de la API de pacientes consumido por los controladores (CU-ADM-01, CU-ADM-10).
 *
 * Permite sustituir el acceso HTTP por una implementación en memoria en las
 * pruebas del controlador.
 */
public interface PatientApiClient {

    /**
     * Da de alta un paciente ({@code POST /api/v1/patients}).
     */
    PatientResponse createPatient(CreatePatientRequest request, String bearerToken)
            throws PatientApiException;

    /**
     * Busca pacientes con filtros multicriterio ({@code GET /api/v1/patients}).
     */
    default List<PatientSummaryModel> searchPatients(PatientSearchCriteria criteria, String bearerToken)
            throws PatientApiException {
        throw new UnsupportedOperationException("searchPatients no implementado");
    }

    /**
     * Consulta la ficha completa de un paciente por ID ({@code GET /api/v1/patients/{id}}).
     */
    default PatientDetailModel getPatientById(Long id, String bearerToken)
            throws PatientApiException {
        throw new UnsupportedOperationException("getPatientById no implementado");
    }

    /**
     * Consulta la ficha completa de un paciente por DNI ({@code GET /api/v1/patients/by-dni/{dni}}).
     */
    default PatientDetailModel getPatientByDni(String dni, String bearerToken)
            throws PatientApiException {
        throw new UnsupportedOperationException("getPatientByDni no implementado");
    }

    /**
     * Consulta la ficha completa de un paciente por SIP ({@code GET /api/v1/patients/by-sip/{sip}}).
     */
    default PatientDetailModel getPatientBySip(String sip, String bearerToken)
            throws PatientApiException {
        throw new UnsupportedOperationException("getPatientBySip no implementado");
    }
}
