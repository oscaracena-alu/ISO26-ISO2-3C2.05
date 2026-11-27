package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;
import es.uclm.esi.iso2.c5.exception.DuplicatePatientException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientService = new PatientService(patientRepository, passwordEncoder);
    }

    static Stream<Arguments> validRegistrationCases() {
        return Stream.of(
                Arguments.of("ana.ruiz", "claveSegura1", "Ana Ruiz", "12345678a", " 600112233 ", "12345678A", "600112233"),
                Arguments.of("luis.gil", "claveSegura2", "Luis Gil", "sip98765", null, "SIP98765", null),
                Arguments.of("marta.sol", "claveSegura3", "Marta Sol", "x1234567l", "   ", "X1234567L", null)
        );
    }

    @ParameterizedTest
    @MethodSource("validRegistrationCases")
    void registerPatient_validData_normalizesAndSaves(String username,
                                                      String password,
                                                      String fullName,
                                                      String dniOrSip,
                                                      String phone,
                                                      String expectedDni,
                                                      String expectedPhone) {
        when(patientRepository.existsByUsername(username)).thenReturn(false);
        when(patientRepository.existsByDniOrSip(expectedDni)).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn("ENC_" + password);
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> {
            Patient entity = invocation.getArgument(0);
            entity.setId(100L);
            return entity;
        });

        CreatePatientRequest request = new CreatePatientRequest(
                "  " + username + "  ",
                password,
                "  " + fullName + "  ",
                dniOrSip,
                phone
        );

        PatientResponse response = patientService.registerPatient(request);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(username, response.username());
        assertEquals(fullName, response.fullName());
        assertEquals(Patient.ROLE_PATIENT, response.role());
        assertEquals(User.STATUS_ACTIVE, response.accountStatus());
        assertEquals(expectedDni, response.dniOrSip());
        assertEquals(expectedPhone, response.phone());

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("ENC_" + password, captor.getValue().getPasswordHash());
        verify(passwordEncoder).encode(password);
    }

    @Test
    void registerPatient_nullRequest_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> patientService.registerPatient(null));
        verifyNoInteractions(patientRepository, passwordEncoder);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void registerPatient_invalidUsername_throwsIllegalArgumentException(String invalidUsername) {
        CreatePatientRequest request = new CreatePatientRequest(
                invalidUsername, "claveSegura1", "Ana Ruiz", "12345678A", "600112233");

        assertThrows(IllegalArgumentException.class, () -> patientService.registerPatient(request));
        verifyNoInteractions(patientRepository, passwordEncoder);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void registerPatient_invalidPassword_throwsIllegalArgumentException(String invalidPassword) {
        CreatePatientRequest request = new CreatePatientRequest(
                "ana.ruiz", invalidPassword, "Ana Ruiz", "12345678A", "600112233");

        assertThrows(IllegalArgumentException.class, () -> patientService.registerPatient(request));
        verifyNoInteractions(patientRepository, passwordEncoder);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void registerPatient_invalidFullName_throwsIllegalArgumentException(String invalidFullName) {
        CreatePatientRequest request = new CreatePatientRequest(
                "ana.ruiz", "claveSegura1", invalidFullName, "12345678A", "600112233");

        assertThrows(IllegalArgumentException.class, () -> patientService.registerPatient(request));
        verifyNoInteractions(patientRepository, passwordEncoder);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void registerPatient_invalidDniOrSip_throwsIllegalArgumentException(String invalidDni) {
        CreatePatientRequest request = new CreatePatientRequest(
                "ana.ruiz", "claveSegura1", "Ana Ruiz", invalidDni, "600112233");

        assertThrows(IllegalArgumentException.class, () -> patientService.registerPatient(request));
        verifyNoInteractions(patientRepository, passwordEncoder);
    }

    @Test
    void registerPatient_duplicateUsername_throwsDuplicatePatientException() {
        when(patientRepository.existsByUsername("ana.ruiz")).thenReturn(true);

        CreatePatientRequest request = new CreatePatientRequest(
                "ana.ruiz", "claveSegura1", "Ana Ruiz", "12345678A", "600112233");

        assertThrows(DuplicatePatientException.class, () -> patientService.registerPatient(request));
        verify(patientRepository, never()).existsByDniOrSip(any());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerPatient_duplicateDniOrSip_throwsDuplicatePatientException() {
        when(patientRepository.existsByUsername("ana.ruiz")).thenReturn(false);
        when(patientRepository.existsByDniOrSip("12345678A")).thenReturn(true);

        CreatePatientRequest request = new CreatePatientRequest(
                "ana.ruiz", "claveSegura1", "Ana Ruiz", "12345678a", "600112233");

        assertThrows(DuplicatePatientException.class, () -> patientService.registerPatient(request));
        verify(patientRepository, never()).save(any());
    }
}