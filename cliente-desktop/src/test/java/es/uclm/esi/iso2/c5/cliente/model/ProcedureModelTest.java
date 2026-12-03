package es.uclm.esi.iso2.c5.cliente.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del modelo del catálogo de tipos de prueba (CU-SYS-02).
 *
 * <p>Agrupa en una sola clase el registro, los DTOs de alta y actualización,
 * los criterios de búsqueda y el modelo de tabla, siguiendo el mismo patrón
 * que el modelo de gestión de roles.</p>
 */
class ProcedureModelTest {

    @Nested
    @DisplayName("Registro de tipo de prueba")
    class RegistroDeTipoDePrueba {

        @Test
        @DisplayName("Los textos nulos se normalizan a cadena vacía")
        void nullTextsAreNormalized() {
            ProcedureModel model = new ProcedureModel(1L, null, null, null, null,
                    false, false, true);

            assertAll(
                    () -> assertEquals("", model.name()),
                    () -> assertEquals("", model.type()),
                    () -> assertEquals("", model.priorPreparation()),
                    () -> assertNull(model.estimatedDuration()));
        }

        @Test
        @DisplayName("Los textos de presentación usan un guion cuando no hay dato")
        void displayNamesUseDashWhenEmpty() {
            ProcedureModel empty = new ProcedureModel(1L, "Prueba", "", null, "",
                    false, false, true);
            ProcedureModel full = new ProcedureModel(2L, "Tórax", "Radiografía", 15,
                    "Ayuno no necesario", false, false, true);

            assertAll(
                    () -> assertEquals("—", empty.modalityDisplayName()),
                    () -> assertEquals("—", empty.durationDisplayName()),
                    () -> assertEquals("—", empty.priorPreparationDisplayName()),
                    () -> assertEquals("Radiografía", full.modalityDisplayName()),
                    () -> assertEquals("15 min", full.durationDisplayName()),
                    () -> assertEquals("Ayuno no necesario", full.priorPreparationDisplayName()));
        }
    }

    @Nested
    @DisplayName("Criterios de búsqueda")
    class CriteriosDeBusqueda {

        @Test
        @DisplayName("empty crea un filtro sin criterios")
        void emptyHasNoCriteria() {
            ProcedureFilter filter = ProcedureFilter.empty();

            assertAll(
                    () -> assertEquals("", filter.name()),
                    () -> assertEquals("", filter.modality()),
                    () -> assertNull(filter.active()),
                    () -> assertFalse(filter.hasName()),
                    () -> assertFalse(filter.hasModality()),
                    () -> assertFalse(filter.hasActive()));
        }

        @Test
        @DisplayName("El constructor recorta espacios y normaliza nulos")
        void constructorTrimsAndNormalizes() {
            ProcedureFilter filter = new ProcedureFilter("  TAC  ", null, Boolean.TRUE);

            assertAll(
                    () -> assertEquals("TAC", filter.name()),
                    () -> assertEquals("", filter.modality()),
                    () -> assertTrue(filter.hasName()),
                    () -> assertFalse(filter.hasModality()),
                    () -> assertTrue(filter.hasActive()));
        }

        @Test
        @DisplayName("hasModality detecta una modalidad informada")
        void hasModalityDetectsValue() {
            ProcedureFilter filter = new ProcedureFilter("", "Tomografía", null);

            assertAll(
                    () -> assertTrue(filter.hasModality()),
                    () -> assertFalse(filter.hasName()),
                    () -> assertFalse(filter.hasActive()));
        }
    }

    @Nested
    @DisplayName("DTO de actualización")
    class Actualizacion {

        private final ProcedureModel procedure = new ProcedureModel(
                7L, "TAC craneal", "Tomografía", 30, "Retirar objetos metálicos",
                true, true, true);

        @Test
        @DisplayName("from copia todos los campos del registro existente")
        void fromCopiesAllFields() {
            ProcedureUpdateRequest request = ProcedureUpdateRequest.from(procedure);

            assertAll(
                    () -> assertEquals("TAC craneal", request.name()),
                    () -> assertEquals("Tomografía", request.type()),
                    () -> assertEquals(30, request.estimatedDuration().intValue()),
                    () -> assertEquals("Retirar objetos metálicos", request.priorPreparation()),
                    () -> assertTrue(request.requiresContrast()),
                    () -> assertTrue(request.requiresConsent()),
                    () -> assertTrue(request.active()));
        }

        @Test
        @DisplayName("deactivate conserva los datos y marca el registro como inactivo (D-035)")
        void deactivateKeepsDataAndSetsInactive() {
            ProcedureUpdateRequest request = ProcedureUpdateRequest.deactivate(procedure);

            assertAll(
                    () -> assertEquals("TAC craneal", request.name()),
                    () -> assertEquals("Tomografía", request.type()),
                    () -> assertEquals(30, request.estimatedDuration().intValue()),
                    () -> assertEquals("Retirar objetos metálicos", request.priorPreparation()),
                    () -> assertTrue(request.requiresContrast()),
                    () -> assertTrue(request.requiresConsent()),
                    () -> assertFalse(request.active()));
        }

        @Test
        @DisplayName("from y deactivate rechazan un registro nulo")
        void factoriesRejectNull() {
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> ProcedureUpdateRequest.from(null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> ProcedureUpdateRequest.deactivate(null)));
        }
    }

    @Nested
    @DisplayName("Modelo de tabla")
    class Tabla {

        private ProcedureTableModel model;
        private ProcedureModel torax;
        private ProcedureModel tac;
        private ProcedureModel inactive;

        @BeforeEach
        void preparar() {
            model = new ProcedureTableModel();

            torax = new ProcedureModel(1L, "Tórax", "Radiografía convencional", 15,
                    "Ayuno no necesario", false, false, true);
            tac = new ProcedureModel(2L, "TAC craneal", "Tomografía", 30,
                    "Retirar objetos metálicos", true, true, true);
            inactive = new ProcedureModel(3L, "RM lumbar", "Resonancia magnética", null,
                    "", false, false, false);
        }

        @Test
        @DisplayName("Inicialmente la tabla está vacía y tiene siete columnas")
        void initialTableState() {
            assertAll(
                    () -> assertEquals(0, model.getRowCount()),
                    () -> assertEquals(7, model.getColumnCount()),
                    () -> assertEquals("DENOMINACIÓN", model.getColumnName(0)),
                    () -> assertEquals("MODALIDAD", model.getColumnName(1)),
                    () -> assertEquals("DURACIÓN", model.getColumnName(2)),
                    () -> assertEquals("CONTRASTE", model.getColumnName(3)),
                    () -> assertEquals("CONSENTIMIENTO", model.getColumnName(4)),
                    () -> assertEquals("ESTADO", model.getColumnName(5)),
                    () -> assertEquals("ACCIONES", model.getColumnName(6)),
                    () -> assertEquals(0, model.getTotalProceduresCount()),
                    () -> assertEquals(0, model.getDisplayedProceduresCount()),
                    () -> assertNull(model.getProcedureAt(0)),
                    () -> assertEquals(ProcedureFilter.empty(), model.getCurrentFilter()));
        }

        @Test
        @DisplayName("setProcedures carga la lista completa y expone los registros")
        void setProceduresPopulatesModel() {
            model.setProcedures(List.of(torax, tac, inactive));

            assertAll(
                    () -> assertEquals(3, model.getRowCount()),
                    () -> assertEquals(3, model.getTotalProceduresCount()),
                    () -> assertEquals(3, model.getDisplayedProceduresCount()),
                    () -> assertSame(torax, model.getProcedureAt(0)),
                    () -> assertSame(tac, model.getProcedureAt(1)),
                    () -> assertSame(inactive, model.getProcedureAt(2)),
                    () -> assertNull(model.getProcedureAt(3)),
                    () -> assertNull(model.getProcedureAt(-1)),
                    () -> assertEquals(3, model.getAllProcedures().size()),
                    () -> assertEquals(3, model.getDisplayedProcedures().size()));
        }

        @Test
        @DisplayName("setProcedures con null deja la tabla vacía")
        void setNullProceduresClearsModel() {
            model.setProcedures(List.of(torax));
            model.setProcedures(null);

            assertAll(
                    () -> assertEquals(0, model.getRowCount()),
                    () -> assertEquals(0, model.getTotalProceduresCount()));
        }

        @Test
        @DisplayName("Las celdas muestran los atributos formateados y los valores vacíos con guion")
        void cellValuesMatchProcedureAttributes() {
            ProcedureModel blank = new ProcedureModel(4L, "Prueba sin datos", "", null,
                    "", false, false, true);
            model.setProcedures(List.of(torax, blank));

            assertAll(
                    () -> assertEquals("Tórax", model.getValueAt(0, 0)),
                    () -> assertEquals("Radiografía convencional", model.getValueAt(0, 1)),
                    () -> assertEquals("15 min", model.getValueAt(0, 2)),
                    () -> assertEquals("No", model.getValueAt(0, 3)),
                    () -> assertEquals("No", model.getValueAt(0, 4)),
                    () -> assertEquals(Boolean.TRUE, model.getValueAt(0, 5)),
                    () -> assertSame(torax, model.getValueAt(0, 6)),
                    () -> assertNull(model.getValueAt(0, 7)),
                    () -> assertEquals("—", model.getValueAt(1, 1)),
                    () -> assertEquals("—", model.getValueAt(1, 2)),
                    () -> assertNull(model.getValueAt(9, 0)));
        }

        @Test
        @DisplayName("Los tipos de columna permiten renderizar estado booleano y acciones")
        void columnClassesAreTyped() {
            assertAll(
                    () -> assertEquals(String.class, model.getColumnClass(0)),
                    () -> assertEquals(String.class, model.getColumnClass(4)),
                    () -> assertEquals(Boolean.class, model.getColumnClass(5)),
                    () -> assertEquals(Object.class, model.getColumnClass(6)));
        }

        @Test
        @DisplayName("Solo la columna de acciones es editable")
        void onlyActionsColumnIsEditable() {
            assertAll(
                    () -> assertFalse(model.isCellEditable(0, 0)),
                    () -> assertFalse(model.isCellEditable(0, 1)),
                    () -> assertFalse(model.isCellEditable(0, 2)),
                    () -> assertFalse(model.isCellEditable(0, 3)),
                    () -> assertFalse(model.isCellEditable(0, 4)),
                    () -> assertFalse(model.isCellEditable(0, 5)),
                    () -> assertTrue(model.isCellEditable(0, 6)));
        }

        @Test
        @DisplayName("Filtra por nombre con subcadena e insensible a mayúsculas")
        void filtersByName() {
            model.setProcedures(List.of(torax, tac, inactive));

            model.setFilter(new ProcedureFilter("tac", "", null));

            assertAll(
                    () -> assertEquals(1, model.getRowCount()),
                    () -> assertSame(tac, model.getProcedureAt(0)),
                    () -> assertEquals(3, model.getTotalProceduresCount()));
        }

        @Test
        @DisplayName("Filtra por modalidad exacta e insensible a mayúsculas")
        void filtersByModality() {
            model.setProcedures(List.of(torax, tac, inactive));

            model.setFilter(new ProcedureFilter("", "tomografía", null));

            assertAll(
                    () -> assertEquals(1, model.getRowCount()),
                    () -> assertSame(tac, model.getProcedureAt(0)));
        }

        @Test
        @DisplayName("La modalidad no se filtra por subcadena")
        void modalityFilterIsExact() {
            model.setProcedures(List.of(torax, tac));

            model.setFilter(new ProcedureFilter("", "Tomograf", null));

            assertEquals(0, model.getRowCount());
        }

        @Test
        @DisplayName("Filtra por estado activo e inactivo")
        void filtersByActiveState() {
            model.setProcedures(List.of(torax, tac, inactive));

            model.setFilter(new ProcedureFilter("", "", Boolean.TRUE));
            int activeRows = model.getRowCount();

            model.setFilter(new ProcedureFilter("", "", Boolean.FALSE));
            int inactiveRows = model.getRowCount();

            assertAll(
                    () -> assertEquals(2, activeRows),
                    () -> assertEquals(1, inactiveRows),
                    () -> assertSame(inactive, model.getProcedureAt(0)));
        }

        @Test
        @DisplayName("Combina nombre, modalidad y estado")
        void filtersCombineCriteria() {
            model.setProcedures(List.of(torax, tac, inactive));

            model.setFilter(new ProcedureFilter("TAC", "Tomografía", Boolean.TRUE));

            assertAll(
                    () -> assertEquals(1, model.getRowCount()),
                    () -> assertSame(tac, model.getProcedureAt(0)));
        }

        @Test
        @DisplayName("setFilter con null restablece los criterios vacíos")
        void nullFilterResetsCriteria() {
            model.setProcedures(List.of(torax, tac));
            model.setFilter(new ProcedureFilter("TAC", "", null));
            assertEquals(1, model.getRowCount());

            model.setFilter(null);

            assertAll(
                    () -> assertEquals(2, model.getRowCount()),
                    () -> assertEquals(ProcedureFilter.empty(), model.getCurrentFilter()));
        }

        @Test
        @DisplayName("Al recargar los datos se mantiene el filtro activo")
        void setProceduresReappliesCurrentFilter() {
            model.setFilter(new ProcedureFilter("", "", Boolean.TRUE));

            model.setProcedures(List.of(torax, tac, inactive));

            assertAll(
                    () -> assertEquals(2, model.getRowCount()),
                    () -> assertEquals(3, model.getTotalProceduresCount()));
        }

        @Test
        @DisplayName("Las listas expuestas son copias no modificables")
        void exposedListsAreUnmodifiableCopies() {
            model.setProcedures(List.of(torax));

            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> model.getAllProcedures().clear()),
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> model.getDisplayedProcedures().clear()));
        }
    }
}
