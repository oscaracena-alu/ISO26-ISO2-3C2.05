package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingReportSummaryDTO;
import es.uclm.esi.iso2.c5.exception.PacsIntegrationException;
import es.uclm.esi.iso2.c5.service.IPacsClientPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Adaptador simulado y determinista del PACS/WADO (CU-MED-07, RES-12).
 *
 * <p>El contenido se deriva de forma estable a partir del {@code studyUid}, de modo que
 * una misma consulta devuelve siempre los mismos metadatos, referencias WADO e informe.
 * Los UID que comienzan por {@value #FAILURE_PREFIX} simulan un PACS no disponible para
 * poder verificar la degradación del listado y el {@code 502} del detalle.</p>
 */
@Component
public class SimulatedPacsClientAdapter implements IPacsClientPort {

    public static final String FAILURE_PREFIX = "PACS-FAIL";

    private static final Logger log = LoggerFactory.getLogger(SimulatedPacsClientAdapter.class);

    private static final String[] MODALITIES = {"CT", "MR", "CR", "US", "MG"};
    private static final String[] RADIOLOGISTS = {"dr.martinez", "dra.sanz", "dr.romero"};
    private static final String[] FINDINGS = {
            "Sin signos de tromboembolismo pulmonar agudo.",
            "No se observan lesiones focales significativas.",
            "Estudio dentro de los límites de la normalidad.",
            "Leve alteración degenerativa sin repercusión clínica relevante.",
            "Sin hallazgos agudos que justifiquen intervención inmediata."
    };
    private static final String[] CONCLUSIONS = {
            "Se recomienda seguimiento según criterio clínico.",
            "Correlacionar con la historia clínica del paciente.",
            "No se precisa actuación urgente.",
            "Control evolutivo en consulta externa."
    };

    private static final Instant SIGNATURE_BASE = Instant.parse("2026-01-15T09:00:00Z");

    @Override
    public ImagingReportSummaryDTO fetchReportSummary(String studyUid) {
        requireAvailable(studyUid);
        int hash = studyUid.hashCode();
        Long reportId = 8000L + Math.floorMod(hash, 2000);
        String reportStatus = Math.floorMod(hash, 5) == 0 ? "PENDING" : "SIGNED";
        String reportSummary = "Informe radiológico del estudio " + studyUid + ". "
                + FINDINGS[Math.floorMod(hash, FINDINGS.length)];
        int dicomImageCount = 20 + Math.floorMod(hash, 160);

        log.debug("PACS simulado: resumen del informe {} para el estudio {}", reportId, studyUid);
        return new ImagingReportSummaryDTO(reportId, reportStatus, reportSummary, dicomImageCount);
    }

    @Override
    public DicomStudyDetailDTO fetchDicomStudy(String studyUid) {
        requireAvailable(studyUid);
        int hash = studyUid.hashCode();
        int seriesCount = 1 + Math.floorMod(hash, 4);
        List<String> instanceUrls = IntStream.rangeClosed(1, seriesCount)
                .mapToObj(instance -> "/api/v1/pacs/wado?studyUid=" + studyUid + "&instance=" + instance)
                .toList();
        String reportText = "Informe radiológico del estudio " + studyUid + ". "
                + FINDINGS[Math.floorMod(hash, FINDINGS.length)] + " "
                + CONCLUSIONS[Math.floorMod(hash, CONCLUSIONS.length)];
        Instant signedAt = SIGNATURE_BASE.plusSeconds(Math.floorMod(hash, 86_400 * 300));

        log.debug("PACS simulado: detalle DICOM del estudio {} con {} series", studyUid, seriesCount);
        return new DicomStudyDetailDTO(
                studyUid,
                null,
                MODALITIES[Math.floorMod(hash, MODALITIES.length)],
                seriesCount,
                instanceUrls,
                reportText,
                RADIOLOGISTS[Math.floorMod(hash, RADIOLOGISTS.length)],
                signedAt);
    }

    private void requireAvailable(String studyUid) {
        if (studyUid == null || studyUid.isBlank()) {
            throw new PacsIntegrationException("El identificador del estudio es obligatorio para consultar el PACS");
        }
        if (studyUid.startsWith(FAILURE_PREFIX)) {
            throw new PacsIntegrationException(
                    "El PACS no está disponible para el estudio " + studyUid);
        }
    }
}
