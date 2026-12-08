package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;

import java.util.List;

/**
 * Interfaz pasiva (Humble View) para la consulta de informes e imágenes DICOM (CU-MED-07, D-030).
 */
public interface ImagingViewerView {

    void setLoading(boolean loading);

    void showValidationError(String message);

    void showError(String message);

    void displayStudies(List<ImagingStudySummaryDTO> studies);

    void displayDicomStudy(DicomStudyDetailDTO detail);
}
