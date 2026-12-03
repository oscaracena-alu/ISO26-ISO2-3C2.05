package es.uclm.esi.iso2.c5.cliente.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatientTableModelTest {

    @Test
    void tcDsk09_exposesExpectedColumnsAndFormatsRowsCorrectly() {
        PatientTableModel model = new PatientTableModel();
        assertEquals(8, model.getColumnCount());
        assertEquals("DNI", model.getColumnName(0));
        assertEquals("NOMBRE COMPLETO", model.getColumnName(2));
        assertEquals("ACCIONES", model.getColumnName(7));

        PatientSummaryModel active = new PatientSummaryModel(
                1L, "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "FEMALE", "+34600112233", true);
        PatientSummaryModel minimal = new PatientSummaryModel(
                2L, null, "", null, "  ", null, null, "", false);

        model.setPatients(List.of(active, minimal));

        assertEquals(2, model.getRowCount());
        assertEquals("12345678Z", model.getValueAt(0, 0));
        assertEquals("1234567890", model.getValueAt(0, 1));
        assertEquals("Ana López", model.getValueAt(0, 2));
        assertEquals("1990-05-17", model.getValueAt(0, 3));
        assertEquals("FEMALE", model.getValueAt(0, 4));
        assertEquals("+34600112233", model.getValueAt(0, 5));
        assertEquals(Boolean.TRUE, model.getValueAt(0, 6));
        assertEquals("Ver Ficha", model.getValueAt(0, 7));

        assertEquals("—", model.getValueAt(1, 0));
        assertEquals("—", model.getValueAt(1, 2));
        assertEquals("—", model.getValueAt(1, 5));
        assertEquals(Boolean.FALSE, model.getValueAt(1, 6));

        assertFalse(model.isCellEditable(0, 0));
        assertTrue(model.isCellEditable(0, 7));

        assertEquals(active, model.getPatientAt(0));
        assertNull(model.getPatientAt(-1));
        assertNull(model.getPatientAt(99));
        assertEquals("", model.getValueAt(99, 0));

        model.clear();
        assertEquals(0, model.getRowCount());
    }
}
