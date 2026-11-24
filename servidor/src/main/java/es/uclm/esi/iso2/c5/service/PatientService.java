package es.uclm.esi.iso2.c5.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;

@Service
public class PatientService implements IPatientService {

    @Autowired
    private PatientRepository patientRepository;

    @Override
    public PatientResponse createPatient(CreatePatientRequest request) throws Exception {
        if (patientRepository.existsByDni(request.getDni()) || patientRepository.existsBySip(request.getSip())) {
            throw new RuntimeException("El paciente con ese DNI o SIP ya existe"); // O tu excepción personalizada PatientAlreadyExistsException
        }

        Patient patient = new Patient();
        patient.setUsername(request.getDni());
        patient.setPasswordHash("!NO_PASSWORD");
        patient.setFullName(request.getFirstName() + " " + request.getLastName());
        patient.setRole("PATIENT");
        patient.setAccountStatus(User.STATUS_ACTIVE);
        patient.setDni(request.getDni());
        patient.setSip(request.getSip());
        patient.setFirstName(request.getFirstName());
        patient.setLastName(request.getLastName());
        patient.setBirthDate(request.getBirthDate());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());

        Patient saved = patientRepository.save(patient);
        return new PatientResponse(saved);
    }
}