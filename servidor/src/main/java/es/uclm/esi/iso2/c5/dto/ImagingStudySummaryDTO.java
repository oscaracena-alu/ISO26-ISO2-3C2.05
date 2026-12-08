package es.uclm.esi.iso2.c5.dto;

import java.time.LocalDateTime;

/**
 * DTO de salida con el resumen de un estudio radiológico del historial de un paciente
 * (CU-MED-07, D-028).
 */
public class ImagingStudySummaryDTO {

    private String studyUid;
    private Long appointmentId;
    private Long prescriptionId;
    private String testTypeName;
    private LocalDateTime studyDate;
    private Long reportId;
    private String reportStatus;
    private String reportSummary;
    private int dicomImageCount;

    public ImagingStudySummaryDTO() {
    }

    public ImagingStudySummaryDTO(String studyUid,
                                  Long appointmentId,
                                  Long prescriptionId,
                                  String testTypeName,
                                  LocalDateTime studyDate,
                                  Long reportId,
                                  String reportStatus,
                                  String reportSummary,
                                  int dicomImageCount) {
        this.studyUid = studyUid;
        this.appointmentId = appointmentId;
        this.prescriptionId = prescriptionId;
        this.testTypeName = testTypeName;
        this.studyDate = studyDate;
        this.reportId = reportId;
        this.reportStatus = reportStatus;
        this.reportSummary = reportSummary;
        this.dicomImageCount = dicomImageCount;
    }

    public String getStudyUid() {
        return studyUid;
    }

    public void setStudyUid(String studyUid) {
        this.studyUid = studyUid;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(Long prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public String getTestTypeName() {
        return testTypeName;
    }

    public void setTestTypeName(String testTypeName) {
        this.testTypeName = testTypeName;
    }

    public LocalDateTime getStudyDate() {
        return studyDate;
    }

    public void setStudyDate(LocalDateTime studyDate) {
        this.studyDate = studyDate;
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
