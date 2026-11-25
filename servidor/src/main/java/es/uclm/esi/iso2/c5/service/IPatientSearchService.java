package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.PatientDetailResponseDTO;
import es.uclm.esi.iso2.c5.dto.PatientSummaryResponseDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato del servicio de búsqueda y consulta de fichas de pacientes (D-025).
 */
public interface IPatientSearchService {

    List<PatientSummaryResponseDTO> searchPatients(
            String dni, String sip, String name, LocalDate birthDate, Boolean active);

    PatientDetailResponseDTO getPatientById(Long id);

    PatientDetailResponseDTO getPatientByDni(String dni);

    PatientDetailResponseDTO getPatientBySip(String sip);
}
