package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingReportSummaryDTO;
import es.uclm.esi.iso2.c5.exception.PacsIntegrationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatedPacsClientAdapterTest {

    private static final String UID = "1.2.840.113619.2.55.3.604688119.868.1700000001.1";
    private static final Set<String> MODALITIES = Set.of("CT", "MR", "CR", "US", "MG");
    private static final Set<String> STATUSES = Set.of("SIGNED", "PENDING");

    private final SimulatedPacsClientAdapter adapter = new SimulatedPacsClientAdapter();

    @Test
    @DisplayName("TC-SRV-09: El resumen del informe es determinista y respeta los rangos")
    void fetchReportSummary_isDeterministic() {
        ImagingReportSummaryDTO first = adapter.fetchReportSummary(UID);
        ImagingReportSummaryDTO second = adapter.fetchReportSummary(UID);

        assertEquals(first.getReportId(), second.getReportId());
        assertEquals(first.getReportStatus(), second.getReportStatus());
        assertEquals(first.getReportSummary(), second.getReportSummary());
        assertEquals(first.getDicomImageCount(), second.getDicomImageCount());

        assertTrue(first.getReportId() >= 8000 && first.getReportId() < 10000);
        assertTrue(STATUSES.contains(first.getReportStatus()));
        assertTrue(first.getDicomImageCount() >= 20 && first.getDicomImageCount() < 180);
        assertTrue(first.getReportSummary().contains(UID));
    }

    @Test
    @DisplayName("TC-SRV-10: El detalle DICOM es determinista y genera referencias WADO coherentes")
    void fetchDicomStudy_isDeterministic() {
        DicomStudyDetailDTO first = adapter.fetchDicomStudy(UID);
        DicomStudyDetailDTO second = adapter.fetchDicomStudy(UID);

        assertEquals(first.getStudyUid(), second.getStudyUid());
        assertEquals(first.getModality(), second.getModality());
        assertEquals(first.getSeriesCount(), second.getSeriesCount());
        assertEquals(first.getInstanceUrls(), second.getInstanceUrls());
        assertEquals(first.getReportText(), second.getReportText());
        assertEquals(first.getSignedBy(), second.getSignedBy());
        assertEquals(first.getSignedAt(), second.getSignedAt());

        assertTrue(MODALITIES.contains(first.getModality()));
        assertTrue(first.getSeriesCount() >= 1 && first.getSeriesCount() <= 4);
        assertEquals(first.getSeriesCount(), first.getInstanceUrls().size());
        first.getInstanceUrls().forEach(url -> {
            assertTrue(url.startsWith("/api/v1/pacs/wado?studyUid=" + UID));
            assertTrue(url.contains("&instance="));
        });
        assertNotNull(first.getSignedAt());
        assertTrue(first.getReportText().contains(UID));
    }

    @Test
    @DisplayName("TC-SRV-13: Los extremos de seriesCount (1 y 4) generan tantas referencias WADO como series")
    void fetchDicomStudy_seriesCountBoundaries_generateMatchingUrls() {
        DicomStudyDetailDTO single = adapter.fetchDicomStudy(findUidWithSeriesCount(1));
        DicomStudyDetailDTO maximum = adapter.fetchDicomStudy(findUidWithSeriesCount(4));

        assertEquals(1, single.getSeriesCount());
        assertEquals(1, single.getInstanceUrls().size());
        assertEquals(4, maximum.getSeriesCount());
        assertEquals(4, maximum.getInstanceUrls().size());
        assertTrue(maximum.getInstanceUrls().get(3).contains("instance=4"));
    }

    private String findUidWithSeriesCount(int expected) {
        for (int i = 0; i < 1000; i++) {
            String candidate = "1.2.3." + i;
            if (adapter.fetchDicomStudy(candidate).getSeriesCount() == expected) {
                return candidate;
            }
        }
        throw new IllegalStateException("No se encontró un UID determinista con " + expected + " series");
    }

    @Test
    @DisplayName("TC-SRV-11: Los UID de fallo simulan un PACS no disponible en ambos métodos")
    void failurePrefix_throwsPacsIntegrationException() {
        assertThrows(PacsIntegrationException.class,
                () -> adapter.fetchReportSummary("PACS-FAIL-1"));
        assertThrows(PacsIntegrationException.class,
                () -> adapter.fetchDicomStudy("PACS-FAIL-1"));
    }

    @Test
    @DisplayName("TC-SRV-12: Un UID nulo o vacío se rechaza como respuesta inválida del PACS")
    void blankStudyUid_throwsPacsIntegrationException() {
        assertThrows(PacsIntegrationException.class, () -> adapter.fetchReportSummary(null));
        assertThrows(PacsIntegrationException.class, () -> adapter.fetchReportSummary("   "));
        assertThrows(PacsIntegrationException.class, () -> adapter.fetchDicomStudy(null));
        assertThrows(PacsIntegrationException.class, () -> adapter.fetchDicomStudy("   "));
    }
}
