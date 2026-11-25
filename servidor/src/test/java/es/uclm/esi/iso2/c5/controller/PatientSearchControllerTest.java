package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.PatientDetailResponseDTO;
import es.uclm.esi.iso2.c5.dto.PatientSummaryResponseDTO;
import es.uclm.esi.iso2.c5.exception.GlobalExceptionHandler;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import es.uclm.esi.iso2.c5.security.PatientSearchAuthInterceptor;
import es.uclm.esi.iso2.c5.service.IPatientSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PatientSearchControllerTest {

    private static final String TEST_SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private MockMvc mockMvc;
    private JwtTokenProvider jwtTokenProvider;
    private String admissionToken;
    private String doctorToken;
    private String adminToken;
    private String patientToken;

    @Mock
    private IPatientSearchService patientSearchService;

    private PatientSummaryResponseDTO summaryDTO;
    private PatientDetailResponseDTO detailDTO;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(TEST_SECRET, 3600000L);
        PatientSearchAuthInterceptor interceptor = new PatientSearchAuthInterceptor(jwtTokenProvider);
        PatientSearchController controller = new PatientSearchController(patientSearchService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addInterceptors(interceptor)
                .build();

        admissionToken = jwtTokenProvider.generateToken(new User("adm1", "h", "Admisión", "ADMISSION", "ACTIVE"));
        doctorToken = jwtTokenProvider.generateToken(new User("doc1", "h", "Médico", "DOCTOR", "ACTIVE"));
        adminToken = jwtTokenProvider.generateToken(new User("admin1", "h", "Admin", "ADMIN", "ACTIVE"));
        patientToken = jwtTokenProvider.generateToken(new User("pat1", "h", "Paciente", "ROLE_PACIENTE", "ACTIVE"));

        Patient p = new Patient();
        p.setId(1L);
        p.setDni("12345678Z");
        p.setSip("12345678");
        p.setFirstName("Juan");
        p.setLastName("Pérez García");
        p.setBirthDate(LocalDate.of(1985, 5, 15));
        p.setGender("MALE");
        p.setPhone("+34600112233");
        p.setEmail("juan.perez@example.com");
        p.setAddress("Calle Mayor 12, Ciudad Real");
        p.setActive(true);
        p.setCreatedAt(LocalDateTime.of(2026, 11, 7, 12, 0));
        p.setUpdatedAt(LocalDateTime.of(2026, 11, 10, 9, 30));

        summaryDTO = new PatientSummaryResponseDTO(p);
        detailDTO = new PatientDetailResponseDTO(p);
    }

    @Test
    @DisplayName("TC-SRV-01 a TC-SRV-05: GET /api/v1/patients devuelve 200 OK para roles autorizados")
    void searchPatientsAuthorizedRoles() throws Exception {
        when(patientSearchService.searchPatients(null, null, "Pérez", null, true))
                .thenReturn(List.of(summaryDTO));

        mockMvc.perform(get("/api/v1/patients")
                        .param("name", "Pérez")
                        .param("active", "true")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].dni", is("12345678Z")));

        when(patientSearchService.searchPatients(null, null, null, null, null))
                .thenReturn(List.of(summaryDTO));

        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-SRV-06: Búsqueda sin coincidencias devuelve 200 OK y []")
    void searchPatientsEmptyList() throws Exception {
        when(patientSearchService.searchPatients("99999999R", null, null, null, null))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/patients")
                        .param("dni", "99999999R")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("TC-SRV-07: Formato de birthDate inválido devuelve 400 Bad Request")
    void invalidBirthDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/patients")
                        .param("birthDate", "fecha-invalida")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-08, TC-SRV-09, TC-SRV-10: GET /api/v1/patients/{id} (200, 404, 400)")
    void getPatientByIdResponses() throws Exception {
        when(patientSearchService.getPatientById(1L)).thenReturn(detailDTO);
        mockMvc.perform(get("/api/v1/patients/1")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.email", is("juan.perez@example.com")));

        when(patientSearchService.getPatientById(9999L))
                .thenThrow(new PatientNotFoundException("No existe ningún paciente registrado con el identificador proporcionado"));
        mockMvc.perform(get("/api/v1/patients/9999")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("PATIENT_NOT_FOUND")));

        when(patientSearchService.getPatientById(-1L))
                .thenThrow(new InvalidSearchCriteriaException("El identificador de paciente debe ser un entero positivo"));
        mockMvc.perform(get("/api/v1/patients/-1")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-11 a TC-SRV-14: Consulta por DNI y por SIP (200 y 404)")
    void getPatientByDniAndSip() throws Exception {
        when(patientSearchService.getPatientByDni("12345678Z")).thenReturn(detailDTO);
        mockMvc.perform(get("/api/v1/patients/by-dni/12345678Z")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dni", is("12345678Z")));

        when(patientSearchService.getPatientByDni("00000000T"))
                .thenThrow(new PatientNotFoundException("No se encontró ningún paciente con el DNI indicado"));
        mockMvc.perform(get("/api/v1/patients/by-dni/00000000T")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("PATIENT_NOT_FOUND")));

        when(patientSearchService.getPatientBySip("12345678")).thenReturn(detailDTO);
        mockMvc.perform(get("/api/v1/patients/by-sip/12345678")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sip", is("12345678")));

        when(patientSearchService.getPatientBySip("00000000"))
                .thenThrow(new PatientNotFoundException("No se encontró ningún paciente con el código SIP indicado"));
        mockMvc.perform(get("/api/v1/patients/by-sip/00000000")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("PATIENT_NOT_FOUND")));
    }

    @Test
    @DisplayName("TC-SRV-15 y TC-SRV-16: Seguridad RBAC (403 Forbidden) y JWT (401 Unauthorized, incluye expirado)")
    void securityRbacAndJwtChecks() throws Exception {
        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        JwtTokenProvider expiredProvider = new JwtTokenProvider(TEST_SECRET, -1000L);
        String expiredToken = expiredProvider.generateToken(new User("adm1", "h", "Admisión", "ADMISSION", "ACTIVE"));
        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ID no numérico en GET /api/v1/patients/{id} devuelve 400 Bad Request")
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/patients/abc")
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isBadRequest());
    }
}
