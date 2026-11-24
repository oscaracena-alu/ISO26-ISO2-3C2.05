package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;

public interface IPatientService {
    PatientResponse createPatient(CreatePatientRequest request) throws Exception;
}