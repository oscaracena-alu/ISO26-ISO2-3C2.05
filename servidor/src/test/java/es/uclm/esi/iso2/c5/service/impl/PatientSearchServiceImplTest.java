package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.PatientDetailResponseDTO;
import es.uclm.esi.iso2.c5.dto.PatientSummaryResponseDTO;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.service.IHisAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientSearchServiceImplTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private IHisAdapter hisAdapter;

    private PatientSearchServiceImpl service;
    private Patient samplePatient;

    @BeforeEach
    void setUp() {
        service = new PatientSearchServiceImpl(patientRepository, auditLogRepository, hisAdapter);

        samplePatient = new Patient();
        samplePatient.setId(1L);
        samplePatient.setUsername("12345678Z");
        samplePatient.setDni("12345678Z");
        samplePatient.setSip("12345678");
        samplePatient.setFirstName("Juan");
        samplePatient.setLastName("Pérez García");
        samplePatient.setBirthDate(LocalDate.of(1985, 5, 15));
        samplePatient.setGender("MALE");
        samplePatient.setPhone("+34600112233");
        samplePatient.setEmail("juan.perez@example.com");
        samplePatient.setAddress("Calle Mayor 12, Ciudad Real");
        samplePatient.setActive(true);
        samplePatient.setCreatedAt(LocalDateTime.of(2026, 11, 7, 12, 0));
        samplePatient.setUpdatedAt(LocalDateTime.of(2026, 11, 10, 9, 30));
    }

    @Test
    @DisplayName("TC-SRV-01: Búsqueda por DNI exacto con espacios periféricos")
    void searchByDniTrimsAndNormalizesCase() {
        when(patientRepository.findByCriteria("12345678Z", null, null, null, null))
                .thenReturn(List.of(samplePatient));

        List<PatientSummaryResponseDTO> result =
                service.searchPatients("  12345678z  ", "  ", null, null, null);

        assertEquals(1, result.size());
        assertEquals("12345678Z", result.get(0).getDni());
        assertEquals("Juan", result.get(0).getFirstName());
        assertTrue(result.get(0).isActive());
        verify(hisAdapter).queryCensus("12345678Z", null, null);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("TC-SRV-02: Búsqueda por SIP exacto")
    void searchBySip() {
        when(patientRepository.findByCriteria(null, "12345678", null, null, null))
                .thenReturn(List.of(samplePatient));

        List<PatientSummaryResponseDTO> result =
                service.searchPatients(null, "12345678", null, null, null);

        assertEquals(1, result.size());
        assertEquals("12345678", result.get(0).getSip());
    }

    @Test
    @DisplayName("TC-SRV-03 y TC-SRV-17: Búsqueda por nombre escapando comodines SQL")
    void searchByNameEscapesWildcards() {
        when(patientRepository.findByCriteria(null, null, "\\%\\_\\\\test", null, null))
                .thenReturn(List.of());

        List<PatientSummaryResponseDTO> result =
                service.searchPatients(null, null, " %_\\test ", null, null);

        assertTrue(result.isEmpty());
        verify(patientRepository).findByCriteria(null, null, "\\%\\_\\\\test", null, null);
    }

    @Test
    @DisplayName("TC-SRV-04 y TC-SRV-05: Búsqueda sin filtros y con fecha y estado")
    void searchAllAndByBirthDateAndActive() {
        when(patientRepository.findByCriteria(null, null, null, LocalDate.of(1985, 5, 15), true))
                .thenReturn(List.of(samplePatient));

        List<PatientSummaryResponseDTO> result =
                service.searchPatients(null, null, null, LocalDate.of(1985, 5, 15), true);

        assertEquals(1, result.size());
        assertEquals(LocalDate.of(1985, 5, 15), result.get(0).getBirthDate());
    }

    @Test
    @DisplayName("TC-SRV-07: Límites de birthDate (hoy, -125 años válidos; mañana, -126 años inválidos)")
    void rejectInvalidBirthDates() {
        when(patientRepository.findByCriteria(isNull(), isNull(), isNull(), any(LocalDate.class), isNull()))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> service.searchPatients(null, null, null, LocalDate.now(), null));
        assertDoesNotThrow(() -> service.searchPatients(null, null, null, LocalDate.now().minusYears(125), null));

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, null, null, tomorrow, null));

        LocalDate tooOld = LocalDate.now().minusYears(126);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, null, null, tooOld, null));
    }

    @Test
    @DisplayName("TC-SRV-18: Valores límite pesados de longitud de name (0, 1, 2, 99, 100 válido; 101 inválido)")
    void boundaryValuesForNameLength() {
        when(patientRepository.findByCriteria(isNull(), isNull(), any(), isNull(), isNull()))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> service.searchPatients(null, null, "", null, null));
        assertDoesNotThrow(() -> service.searchPatients(null, null, "A", null, null));
        assertDoesNotThrow(() -> service.searchPatients(null, null, "AB", null, null));
        assertDoesNotThrow(() -> service.searchPatients(null, null, "A".repeat(99), null, null));
        assertDoesNotThrow(() -> service.searchPatients(null, null, "A".repeat(100), null, null));

        String over100 = "A".repeat(101);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, null, over100, null, null));
    }

    @Test
    @DisplayName("CE5, CE6, CE7, CE11, CE12: Validación de DNI y SIP (longitudes límite, módulo 23 e inyección)")
    void rejectInvalidDniAndSipInSearch() {
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients("12345Z", null, null, null, null));
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients("1234567890Z", null, null, null, null));
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients("12345678A", null, null, null, null));
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients("' OR '1'='1", null, null, null, null));

        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, "SIP123", null, null, null));
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, "12345", null, null, null));
        assertThrows(InvalidSearchCriteriaException.class,
                () -> service.searchPatients(null, "1234567890123456", null, null, null));

        when(patientRepository.findByCriteria(isNull(), anyString(), isNull(), isNull(), isNull()))
                .thenReturn(List.of());
        assertDoesNotThrow(() -> service.searchPatients(null, "123456", null, null, null));
        assertDoesNotThrow(() -> service.searchPatients(null, "123456789012345", null, null, null));
    }

    @Test
    @DisplayName("TC-SRV-08, TC-SRV-09, TC-SRV-10: getPatientById válido, inexistente y <= 0")
    void getPatientByIdScenarios() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        PatientDetailResponseDTO dto = service.getPatientById(1L);
        assertEquals(1L, dto.getId());
        assertEquals("juan.perez@example.com", dto.getEmail());
        assertNotNull(dto.getUpdatedAt());

        when(patientRepository.findById(9999L)).thenReturn(Optional.empty());
        assertThrows(PatientNotFoundException.class, () -> service.getPatientById(9999L));

        assertThrows(InvalidSearchCriteriaException.class, () -> service.getPatientById(0L));
        assertThrows(InvalidSearchCriteriaException.class, () -> service.getPatientById(-1L));
        assertThrows(InvalidSearchCriteriaException.class, () -> service.getPatientById(null));
    }

    @Test
    @DisplayName("TC-SRV-11 y TC-SRV-12: getPatientByDni válido, inexistente y vacío")
    void getPatientByDniScenarios() {
        when(patientRepository.findByDni("12345678Z")).thenReturn(Optional.of(samplePatient));
        PatientDetailResponseDTO dto = service.getPatientByDni("12345678z");
        assertEquals("12345678Z", dto.getDni());

        when(patientRepository.findByDni("00000000T")).thenReturn(Optional.empty());
        assertThrows(PatientNotFoundException.class, () -> service.getPatientByDni("00000000T"));
        assertThrows(InvalidSearchCriteriaException.class, () -> service.getPatientByDni("  "));
    }

    @Test
    @DisplayName("TC-SRV-13 y TC-SRV-14: getPatientBySip válido, inexistente y vacío")
    void getPatientBySipScenarios() {
        when(patientRepository.findBySip("12345678")).thenReturn(Optional.of(samplePatient));
        PatientDetailResponseDTO dto = service.getPatientBySip("12345678");
        assertEquals("12345678", dto.getSip());

        when(patientRepository.findBySip("00000000")).thenReturn(Optional.empty());
        assertThrows(PatientNotFoundException.class, () -> service.getPatientBySip("00000000"));
        assertThrows(InvalidSearchCriteriaException.class, () -> service.getPatientBySip(""));
    }

    @Test
    @DisplayName("SimulatedHisAdapter se ejecuta sin errores")
    void simulatedHisAdapterExecutes() {
        SimulatedHisAdapter adapter = new SimulatedHisAdapter();
        assertDoesNotThrow(() -> adapter.queryCensus("12345678Z", "12345678", "Juan"));
    }
}
