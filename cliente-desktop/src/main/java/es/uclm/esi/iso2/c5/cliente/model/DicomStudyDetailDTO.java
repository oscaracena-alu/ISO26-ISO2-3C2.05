package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Detalle de un estudio DICOM con sus metadatos, instancias e informe firmado (CU-MED-07).
 *
 * Refleja el contrato de {@code GET /api/v1/imaging-studies/{studyUid}/dicom}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DicomStudyDetailDTO(
        String studyUid,
        Long patientId,
        String modality,
        Integer seriesCount,
        List<String> instanceUrls,
        String reportText,
        String signedBy,
        String signedAt
) {

    public DicomStudyDetailDTO {
        instanceUrls = instanceUrls == null ? List.of() : List.copyOf(instanceUrls);
    }
}
