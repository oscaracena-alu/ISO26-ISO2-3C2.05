package es.uclm.esi.iso2.c5.controller;

import java.time.LocalDate;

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
            "12345678A, SIP1001, Ana, Ruiz, 1990-05-10, FEMALE, 600112233",
            "87654321B, SIP1002, Carlos, Diaz, 1985-11-20, MALE, 611223344"
    })
    void createPatient_validRequest_returnsCreated(String dni,
                                                   String sip,
                                                   String firstName,
                                                   String lastName,
                                                   String birthDate,
                                                   String gender,
                                                   String phone) {
        CreatePatientRequest request = new CreatePatientRequest();
        request.setDni(dni);
        request.setSip(sip);
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setBirthDate(LocalDate.parse(birthDate));
        request.setGender(gender);
        request.setPhone(phone);

        Patient patient = new Patient();
        patient.setId(1L);
        patient.setDni(dni);
        patient.setSip(sip);
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setBirthDate(LocalDate.parse(birthDate));
        patient.setGender(gender);
        patient.setPhone(phone);
        PatientResponse expected = new PatientResponse(patient);

        when(patientService.createPatient(request)).thenReturn(expected);

        ResponseEntity<PatientResponse> response = patientController.createPatient(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(patientService).createPatient(request);
    }

    @Test
    void createPatient_nullBody_returnsCreatedWithServiceResult() {
        Patient patient = new Patient();
        patient.setId(2L);
        patient.setDni("11111111A");
        patient.setSip("SIP2000");
        PatientResponse expected = new PatientResponse(patient);

        when(patientService.createPatient(null)).thenReturn(expected);

        ResponseEntity<PatientResponse> response = patientController.createPatient(null);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
    }
}
