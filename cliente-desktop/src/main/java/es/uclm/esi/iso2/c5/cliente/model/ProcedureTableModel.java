package es.uclm.esi.iso2.c5.cliente.model;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Modelo de tabla Swing para listar y filtrar tipos de prueba (MVC Desktop).
 *
 * <p>Aplica los mismos criterios que el controlador (D-037) para que la tabla
 * pueda usarse de forma aislada en las pruebas y la vista no contenga lógica
 * de filtrado.</p>
 */
public class ProcedureTableModel extends AbstractTableModel {

    private static final String[] COLUMN_NAMES = {
            "DENOMINACIÓN",
            "MODALIDAD",
            "DURACIÓN",
            "CONTRASTE",
            "CONSENTIMIENTO",
            "ESTADO",
            "ACCIONES"
    };

    private final List<ProcedureModel> allProcedures = new ArrayList<>();
    private final List<ProcedureModel> displayedProcedures = new ArrayList<>();
    private ProcedureFilter currentFilter = ProcedureFilter.empty();

    public ProcedureTableModel() {
    }

    public synchronized void setProcedures(List<ProcedureModel> procedures) {
        allProcedures.clear();
        if (procedures != null) {
            allProcedures.addAll(procedures);
        }
        applyFilter();
    }

    public synchronized void setFilter(ProcedureFilter filter) {
        this.currentFilter = Objects.requireNonNullElseGet(filter, ProcedureFilter::empty);
        applyFilter();
    }

    public ProcedureFilter getCurrentFilter() {
        return currentFilter;
    }

    private void applyFilter() {
        displayedProcedures.clear();
        String name = currentFilter.name().toLowerCase(Locale.ROOT);
        String modality = currentFilter.modality().toLowerCase(Locale.ROOT);

        for (ProcedureModel procedure : allProcedures) {
            if (!name.isEmpty()
                    && !procedure.name().toLowerCase(Locale.ROOT).contains(name)) {
                continue;
            }
            if (!modality.isEmpty()
                    && !procedure.type().toLowerCase(Locale.ROOT).equals(modality)) {
                continue;
            }
            if (currentFilter.active() != null
                    && procedure.active() != currentFilter.active()) {
                continue;
            }
            displayedProcedures.add(procedure);
        }

        fireTableDataChanged();
    }

    public synchronized ProcedureModel getProcedureAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < displayedProcedures.size()) {
            return displayedProcedures.get(rowIndex);
        }
        return null;
    }

    public synchronized int getTotalProceduresCount() {
        return allProcedures.size();
    }

    public synchronized int getDisplayedProceduresCount() {
        return displayedProcedures.size();
    }

    public synchronized List<ProcedureModel> getAllProcedures() {
        return Collections.unmodifiableList(new ArrayList<>(allProcedures));
    }

    public synchronized List<ProcedureModel> getDisplayedProcedures() {
        return Collections.unmodifiableList(new ArrayList<>(displayedProcedures));
    }

    @Override
    public int getRowCount() {
        return displayedProcedures.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 5 -> Boolean.class; // Estado
            case 6 -> Object.class;  // Acciones
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ProcedureModel procedure = getProcedureAt(rowIndex);
        if (procedure == null) {
            return null;
        }

        return switch (columnIndex) {
            case 0 -> procedure.name();
            case 1 -> procedure.modalityDisplayName();
            case 2 -> procedure.durationDisplayName();
            case 3 -> procedure.requiresContrast() ? "Sí" : "No";
            case 4 -> procedure.requiresConsent() ? "Sí" : "No";
            case 5 -> procedure.active();
            case 6 -> procedure;
            default -> null;
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return columnIndex == 6; // Solo la columna de acciones es interactiva
    }
}
