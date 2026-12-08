package es.uclm.esi.iso2.c5.dto;

import java.time.Instant;
import java.util.List;

/**
 * DTO de salida con los metadatos DICOM, las referencias WADO y el informe de un estudio
 * (CU-MED-07, D-028).
 */
public class DicomStudyDetailDTO {

    private String studyUid;
    private Long patientId;
    private String modality;
    private int seriesCount;
    private List<String> instanceUrls;
    private String reportText;
    private String signedBy;
    private Instant signedAt;

    public DicomStudyDetailDTO() {
    }

    public DicomStudyDetailDTO(String studyUid,
                               Long patientId,
                               String modality,
                               int seriesCount,
                               List<String> instanceUrls,
                               String reportText,
                               String signedBy,
                               Instant signedAt) {
        this.studyUid = studyUid;
        this.patientId = patientId;
        this.modality = modality;
        this.seriesCount = seriesCount;
        this.instanceUrls = instanceUrls;
        this.reportText = reportText;
        this.signedBy = signedBy;
        this.signedAt = signedAt;
    }

    public String getStudyUid() {
        return studyUid;
    }

    public void setStudyUid(String studyUid) {
        this.studyUid = studyUid;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getModality() {
        return modality;
    }

    public void setModality(String modality) {
        this.modality = modality;
    }

    public int getSeriesCount() {
        return seriesCount;
    }

    public void setSeriesCount(int seriesCount) {
        this.seriesCount = seriesCount;
    }

    public List<String> getInstanceUrls() {
        return instanceUrls;
    }

    public void setInstanceUrls(List<String> instanceUrls) {
        this.instanceUrls = instanceUrls;
    }

    public String getReportText() {
        return reportText;
    }

    public void setReportText(String reportText) {
        this.reportText = reportText;
    }

    public String getSignedBy() {
        return signedBy;
    }

    public void setSignedBy(String signedBy) {
        this.signedBy = signedBy;
    }

    public Instant getSignedAt() {
        return signedAt;
    }

    public void setSignedAt(Instant signedAt) {
        this.signedAt = signedAt;
    }
}
