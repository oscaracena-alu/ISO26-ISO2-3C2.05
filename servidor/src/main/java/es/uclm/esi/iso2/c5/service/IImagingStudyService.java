package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingStudySummaryDTO;

import java.util.List;

/**
 * Contrato de servicio para la consulta de informes e imágenes DICOM (CU-MED-07, D-025).
 */
public interface IImagingStudyService {

    List<ImagingStudySummaryDTO> getPatientImagingStudies(Long patientId, String doctorUsername);

    DicomStudyDetailDTO getDicomStudyDetail(String studyUid, String doctorUsername);
}
