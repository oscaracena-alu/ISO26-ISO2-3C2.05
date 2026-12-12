package es.uclm.esi.iso2.c5.dto;

/**
 * DTO interno devuelto por el puerto PACS con el resumen del informe de un estudio
 * (CU-MED-07, RNF-CAL-05). Evita cargar las series completas al construir el listado.
 */
public class ImagingReportSummaryDTO {

    private Long reportId;
    private String reportStatus;
    private String reportSummary;
    private int dicomImageCount;

    public ImagingReportSummaryDTO() {
    }

    public ImagingReportSummaryDTO(Long reportId,
                                   String reportStatus,
                                   String reportSummary,
                                   int dicomImageCount) {
        this.reportId = reportId;
        this.reportStatus = reportStatus;
        this.reportSummary = reportSummary;
        this.dicomImageCount = dicomImageCount;
    }

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public String getReportStatus() {
        return reportStatus;
    }

    public void setReportStatus(String reportStatus) {
        this.reportStatus = reportStatus;
    }

    public String getReportSummary() {
        return reportSummary;
    }

    public void setReportSummary(String reportSummary) {
        this.reportSummary = reportSummary;
    }

    public int getDicomImageCount() {
        return dicomImageCount;
    }

    public void setDicomImageCount(int dicomImageCount) {
        this.dicomImageCount = dicomImageCount;
    }
}
