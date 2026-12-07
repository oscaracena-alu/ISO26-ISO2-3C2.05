package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.security.ImagingAuthInterceptor;
import es.uclm.esi.iso2.c5.service.IImagingStudyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para la consulta de informes e imágenes DICOM (CU-MED-07).
 */
@RestController
@CrossOrigin(origins = "*")
public class ImagingStudyController {

    private final IImagingStudyService imagingStudyService;

    public ImagingStudyController(IImagingStudyService imagingStudyService) {
        this.imagingStudyService = imagingStudyService;
    }

    @GetMapping("/api/v1/patients/{patientId}/imaging-studies")
    public ResponseEntity<List<ImagingStudySummaryDTO>> getPatientImagingStudies(
            @PathVariable("patientId") Long patientId,
            @RequestAttribute(ImagingAuthInterceptor.AUTH_USERNAME_ATTRIBUTE) String doctorUsername) {
        List<ImagingStudySummaryDTO> studies =
                imagingStudyService.getPatientImagingStudies(patientId, doctorUsername);
        return ResponseEntity.ok(studies);
    }

    @GetMapping("/api/v1/imaging-studies/{studyUid}/dicom")
    public ResponseEntity<DicomStudyDetailDTO> getDicomStudyDetail(
            @PathVariable("studyUid") String studyUid,
            @RequestAttribute(ImagingAuthInterceptor.AUTH_USERNAME_ATTRIBUTE) String doctorUsername) {
        DicomStudyDetailDTO detail =
                imagingStudyService.getDicomStudyDetail(studyUid, doctorUsername);
        return ResponseEntity.ok(detail);
    }
}
