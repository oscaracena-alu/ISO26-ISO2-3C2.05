package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.PatientDetailResponseDTO;
import es.uclm.esi.iso2.c5.dto.PatientSummaryResponseDTO;
import es.uclm.esi.iso2.c5.service.IPatientSearchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST para la búsqueda multicriterio y consulta de fichas de pacientes (CU-ADM-10).
 */
@RestController
@RequestMapping("/api/v1/patients")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('ADMISSION', 'DOCTOR', 'ADMIN')")
public class PatientSearchController {

    private final IPatientSearchService patientSearchService;

    public PatientSearchController(IPatientSearchService patientSearchService) {
        this.patientSearchService = patientSearchService;
    }

    @GetMapping
    public ResponseEntity<List<PatientSummaryResponseDTO>> searchPatients(
            @RequestParam(value = "dni", required = false) String dni,
            @RequestParam(value = "sip", required = false) String sip,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "birthDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @RequestParam(value = "active", required = false) Boolean active) {
        List<PatientSummaryResponseDTO> results =
                patientSearchService.searchPatients(dni, sip, name, birthDate, active);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientDetailResponseDTO> getPatientById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(patientSearchService.getPatientById(id));
    }

    @GetMapping("/by-dni/{dni}")
    public ResponseEntity<PatientDetailResponseDTO> getPatientByDni(@PathVariable("dni") String dni) {
        return ResponseEntity.ok(patientSearchService.getPatientByDni(dni));
    }

    @GetMapping("/by-sip/{sip}")
    public ResponseEntity<PatientDetailResponseDTO> getPatientBySip(@PathVariable("sip") String sip) {
        return ResponseEntity.ok(patientSearchService.getPatientBySip(sip));
    }
}
