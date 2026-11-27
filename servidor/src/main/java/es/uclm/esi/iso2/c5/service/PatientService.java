package es.uclm.esi.iso2.c5.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;
import es.uclm.esi.iso2.c5.exception.DuplicatePatientException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;

@Service
public class PatientService implements IPatientService {

    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    public PatientService(PatientRepository patientRepository, PasswordEncoder passwordEncoder) {
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public PatientResponse registerPatient(CreatePatientRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de alta de paciente no puede ser nula");
        }
        if (request.username() == null || request.username().isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        if (request.fullName() == null || request.fullName().isBlank()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio");
        }
        if (request.dniOrSip() == null || request.dniOrSip().isBlank()) {
            throw new IllegalArgumentException("El DNI o SIP es obligatorio");
        }

        String normalizedUsername = request.username().trim();
        String normalizedDniOrSip = request.dniOrSip().trim().toUpperCase();
        String normalizedFullName = request.fullName().trim();
        String normalizedPhone = (request.phone() != null && !request.phone().isBlank())
                ? request.phone().trim()
                : null;

        if (patientRepository.existsByUsername(normalizedUsername)) {
            throw new DuplicatePatientException("Ya existe un usuario con el nombre de usuario: " + normalizedUsername);
        }

        if (patientRepository.existsByDniOrSip(normalizedDniOrSip)) {
            throw new DuplicatePatientException("Ya existe un paciente registrado con DNI/SIP: " + normalizedDniOrSip);
        }

        String encodedPassword = passwordEncoder.encode(request.password());

        Patient patient = new Patient(
                normalizedUsername,
                encodedPassword,
                normalizedFullName,
                User.STATUS_ACTIVE,
                normalizedDniOrSip,
                normalizedPhone
        );

        Patient saved = patientRepository.save(patient);
        return PatientResponse.fromEntity(saved);
    }
}