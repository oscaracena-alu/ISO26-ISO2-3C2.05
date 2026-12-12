package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;

import java.util.List;

/**
 * Contrato del cliente HTTP para consultar informes e imágenes DICOM (CU-MED-07).
 */
public interface ImagingApiClient {

    List<ImagingStudySummaryDTO> getPatientImagingStudies(Long patientId) throws ImagingApiException;

    DicomStudyDetailDTO getDicomStudyDetail(String studyUid) throws ImagingApiException;
}
