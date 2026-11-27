package es.uclm.esi.iso2.c5.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.service.IPatientService;

@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

    @Mock
    private IPatientService patientService;

    private PatientController patientController;

    @BeforeEach
    void setUp() {
        patientController = new PatientController(patientService);
    }

    @ParameterizedTest
    @CsvSource({
            "ana.ruiz, claveSegura1, Ana Ruiz, 12345678A, 600112233",
            "carlos.diaz, claveSegura2, Carlos Diaz, 87654321B, 611223344"
    })
    void registerPatient_validRequest_returnsCreated(String username,
                                                  String password,
                                                  String fullName,
                                                  String dniOrSip,
                                                  String phone) {
        CreatePatientRequest request = new CreatePatientRequest(username, password, fullName, dniOrSip, phone);
        PatientResponse expected = new PatientResponse(
                1L, username, fullName, Patient.ROLE_PATIENT, User.STATUS_ACTIVE, dniOrSip, phone);

        when(patientService.registerPatient(request)).thenReturn(expected);

        ResponseEntity<PatientResponse> response = patientController.registerPatient(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(patientService).registerPatient(request);
    }

    @Test
    void registerPatient_nullBody_returnsCreatedWithServiceResult() {
        PatientResponse expected = new PatientResponse(
                2L, "user", "User Name", Patient.ROLE_PATIENT, User.STATUS_ACTIVE, "11111111A", null);
        when(patientService.registerPatient(null)).thenReturn(expected);

        ResponseEntity<PatientResponse> response = patientController.registerPatient(null);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
    }
}