package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingReportSummaryDTO;

/**
 * Puerto de integración con el PACS/WADO externo (CU-MED-07, RES-12).
 *
 * <p>Se separan la consulta del resumen del informe, usada para construir el listado
 * sin cargar las series completas ({@code RNF-CAL-05}), y la consulta del detalle
 * DICOM con las referencias WADO.</p>
 */
public interface IPacsClientPort {

    ImagingReportSummaryDTO fetchReportSummary(String studyUid);

    DicomStudyDetailDTO fetchDicomStudy(String studyUid);
}
