package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.exception.GlobalExceptionHandler;
import es.uclm.esi.iso2.c5.exception.PacsIntegrationException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.security.ImagingAuthInterceptor;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import es.uclm.esi.iso2.c5.service.IImagingStudyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ImagingStudyControllerTest {

    private static final String UID = "1.2.840.113619.2.55.3.1";
    private static final String TOKEN = "Bearer valid-token";

    private MockMvc mockMvc;

    @Mock
    private IImagingStudyService imagingStudyService;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        ImagingStudyController controller = new ImagingStudyController(imagingStudyService);
        ImagingAuthInterceptor interceptor = new ImagingAuthInterceptor(jwtTokenProvider);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private void stubValidToken(String role) {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn(role);
    }

    private void stubUsername(String username) {
        when(jwtTokenProvider.getUsernameFromToken("valid-token")).thenReturn(username);
    }

    private ImagingStudySummaryDTO summary() {
        return new ImagingStudySummaryDTO(
                UID, 5001L, 1001L, "Angio-TC", LocalDateTime.of(2026, 12, 1, 10, 50),
                8001L, "SIGNED", "Sin signos de tromboembolismo pulmonar agudo.", 124);
    }

    private DicomStudyDetailDTO detail() {
        return new DicomStudyDetailDTO(
                UID, 101L, "CT", 3,
                List.of("/api/v1/pacs/wado?studyUid=" + UID + "&instance=1"),
                "Estudio angio-TC torácico sin defectos de repleción.",
                "dr.martinez", Instant.parse("2026-12-01T14:20:00Z"));
    }

    @Test
    @DisplayName("TC-SRV-01: GET del listado con rol DOCTOR devuelve 200 y el resumen de estudios")
    void getPatientImagingStudies_doctor_returns200() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getPatientImagingStudies(101L, "dr.lopez"))
                .thenReturn(List.of(summary()));

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 101L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].studyUid", is(UID)))
                .andExpect(jsonPath("$[0].appointmentId", is(5001)))
                .andExpect(jsonPath("$[0].prescriptionId", is(1001)))
                .andExpect(jsonPath("$[0].testTypeName", is("Angio-TC")))
                .andExpect(jsonPath("$[0].reportId", is(8001)))
                .andExpect(jsonPath("$[0].reportStatus", is("SIGNED")))
                .andExpect(jsonPath("$[0].dicomImageCount", is(124)));

        verify(imagingStudyService).getPatientImagingStudies(101L, "dr.lopez");
    }

    @Test
    @DisplayName("TC-SRV-03: GET del detalle con rol DOCTOR devuelve 200 y los metadatos DICOM")
    void getDicomStudyDetail_doctor_returns200() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getDicomStudyDetail(UID, "dr.lopez")).thenReturn(detail());

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studyUid", is(UID)))
                .andExpect(jsonPath("$.patientId", is(101)))
                .andExpect(jsonPath("$.modality", is("CT")))
                .andExpect(jsonPath("$.seriesCount", is(3)))
                .andExpect(jsonPath("$.instanceUrls", hasSize(1)))
                .andExpect(jsonPath("$.signedBy", is("dr.martinez")));

        verify(imagingStudyService).getDicomStudyDetail(UID, "dr.lopez");
    }

    @Test
    @DisplayName("TC-SRV-08: GET sin token devuelve 401 Unauthorized")
    void withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 101L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-SRV-08b: GET con token inválido devuelve 401 Unauthorized")
    void invalidToken_returns401() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(false);

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-SRV-08c: GET con rol ADMISSION devuelve 403 Forbidden")
    void admissionRole_returns403() throws Exception {
        stubValidToken("ADMISSION");

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 101L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-SRV-08f: GET con rol PATIENT devuelve 403 Forbidden")
    void patientRole_returns403() throws Exception {
        stubValidToken("PATIENT");

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", TOKEN))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-SRV-08d: Un token sin rol se rechaza con 403 Forbidden")
    void tokenWithoutRole_returns403() throws Exception {
        stubValidToken(null);

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", TOKEN))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-SRV-08e: Un token sin usuario se rechaza con 401 Unauthorized")
    void tokenWithoutUsername_returns401() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("   ");

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 101L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-SRV-06: Paciente inexistente devuelve 404 Not Found")
    void patientNotFound_returns404() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getPatientImagingStudies(999L, "dr.lopez"))
                .thenThrow(new PatientNotFoundException("Paciente no encontrado con id: 999"));

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 999L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-SRV-06b: Estudio inexistente devuelve 404 Not Found")
    void studyNotFound_returns404() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getDicomStudyDetail("1.2.404", "dr.lopez"))
                .thenThrow(new ResourceNotFoundException("Estudio no encontrado"));

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", "1.2.404")
                        .header("Authorization", TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-SRV-07: Fallo del PACS devuelve 502 Bad Gateway")
    void pacsFailure_returns502() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getDicomStudyDetail(UID, "dr.lopez"))
                .thenThrow(new PacsIntegrationException("PACS caído"));

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadGateway());
    }

    @Test
    @DisplayName("TC-SRV-04: patientId no numérico devuelve 400 Bad Request")
    void invalidPatientId_return400() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", "abc")
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-04b: patientId=0 y -1 devuelven 400 Bad Request")
    void nonPositivePatientId_return400() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        when(imagingStudyService.getPatientImagingStudies(0L, "dr.lopez"))
                .thenThrow(new IllegalArgumentException("El identificador de paciente debe ser un entero positivo"));
        when(imagingStudyService.getPatientImagingStudies(-1L, "dr.lopez"))
                .thenThrow(new IllegalArgumentException("El identificador de paciente debe ser un entero positivo"));

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 0L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", -1L)
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-05: studyUid en blanco o de 129 caracteres devuelve 400 Bad Request")
    void invalidStudyUid_return400() throws Exception {
        stubValidToken("DOCTOR");
        stubUsername("dr.lopez");
        String tooLong = "1".repeat(129);
        when(imagingStudyService.getDicomStudyDetail("   ", "dr.lopez"))
                .thenThrow(new IllegalArgumentException("El identificador del estudio es obligatorio"));
        when(imagingStudyService.getDicomStudyDetail(tooLong, "dr.lopez"))
                .thenThrow(new IllegalArgumentException("El identificador del estudio no puede superar los 128 caracteres"));

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", "   ")
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", tooLong)
                        .header("Authorization", TOKEN))
                .andExpect(status().isBadRequest());
    }
}
