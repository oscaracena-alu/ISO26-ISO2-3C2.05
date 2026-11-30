package es.uclm.esi.iso2.c5.service;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;
import es.uclm.esi.iso2.c5.exception.DuplicatePatientException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;

class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private PatientService patientService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCreatePatientSuccess() throws Exception {
        // Given (Datos de entrada)
        CreatePatientRequest request = new CreatePatientRequest();
        request.setDni("12345678Z");
        request.setSip("12345678");
        request.setFirstName("Juan");
        request.setLastName("Pérez");
        request.setBirthDate(LocalDate.of(1990, 1, 1));
        request.setGender("MALE");

        when(patientRepository.existsByDni(any())).thenReturn(false);
        when(patientRepository.existsBySip(any())).thenReturn(false);
        
        Patient savedPatient = new Patient();
        savedPatient.setId(1L);
        savedPatient.setDni(request.getDni());
        savedPatient.setSip(request.getSip());
        savedPatient.setFirstName(request.getFirstName());
        savedPatient.setLastName(request.getLastName());
        savedPatient.setBirthDate(request.getBirthDate());
        savedPatient.setGender(request.getGender());

        when(patientRepository.save(any(Patient.class))).thenReturn(savedPatient);

        // When (Ejecutar el método)
        PatientResponse response = patientService.createPatient(request);

        // Then (Verificar oráculo / resultados esperados)
        assertNotNull(response);
        assertEquals("12345678Z", response.getDni());
        assertEquals("Juan", response.getFirstName());

        ArgumentCaptor<Patient> patientCaptor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository, times(1)).save(patientCaptor.capture());
        Patient captured = patientCaptor.getValue();
        assertTrue(captured instanceof User);
        assertEquals("12345678Z", captured.getUsername());
        assertEquals("Juan Pérez", captured.getFullName());
        assertEquals("PATIENT", captured.getRole());
        assertEquals(User.STATUS_ACTIVE, captured.getAccountStatus());
    }

    @Test
    void testCreatePatientAlreadyExists() {
        // Given
        CreatePatientRequest request = new CreatePatientRequest();
        request.setDni("12345678Z");
        request.setSip("12345678");

        when(patientRepository.existsByDni("12345678Z")).thenReturn(true);

        // When & Then (Verificar que lanza la excepción esperada por duplicidad)
        DuplicatePatientException exception = assertThrows(DuplicatePatientException.class, () -> {
            patientService.createPatient(request);
        });

        assertEquals("El paciente con ese DNI o SIP ya existe", exception.getMessage());
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void testCreatePatientAlreadyExistsBySip() {
        CreatePatientRequest request = new CreatePatientRequest();
        request.setDni("12345678Z");
        request.setSip("12345678");

        when(patientRepository.existsByDni("12345678Z")).thenReturn(false);
        when(patientRepository.existsBySip("12345678")).thenReturn(true);

        DuplicatePatientException exception = assertThrows(DuplicatePatientException.class, () -> {
            patientService.createPatient(request);
        });

        assertEquals("El paciente con ese DNI o SIP ya existe", exception.getMessage());
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void testCreatePatientNullRequest() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            patientService.createPatient(null);
        });

        assertEquals("La solicitud de alta de paciente no puede ser nula", exception.getMessage());
        verify(patientRepository, never()).save(any(Patient.class));
    }
}
