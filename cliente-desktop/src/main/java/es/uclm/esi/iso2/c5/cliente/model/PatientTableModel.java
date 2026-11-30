package es.uclm.esi.iso2.c5.cliente.model;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo de tabla tipado para el listado de pacientes en Swing (CU-ADM-10).
 */
public class PatientTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "DNI", "SIP", "NOMBRE COMPLETO", "FECHA NAC.", "GÉNERO", "TELÉFONO", "ESTADO", "ACCIONES"
    };

    private final List<PatientSummaryModel> patients = new ArrayList<>();

    public void setPatients(List<PatientSummaryModel> newPatients) {
        patients.clear();
        if (newPatients != null) {
            patients.addAll(newPatients);
        }
        fireTableDataChanged();
    }

    public PatientSummaryModel getPatientAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= patients.size()) {
            return null;
        }
        return patients.get(rowIndex);
    }

    public void clear() {
        patients.clear();
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return patients.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return columnIndex == 7;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        PatientSummaryModel p = getPatientAt(rowIndex);
        if (p == null) {
            return "";
        }
        return switch (columnIndex) {
            case 0 -> safe(p.dni());
            case 1 -> safe(p.sip());
            case 2 -> fullName(p);
            case 3 -> safe(p.birthDate());
            case 4 -> safe(p.gender());
            case 5 -> safe(p.phone());
            case 6 -> p.active();
            case 7 -> "Ver Ficha";
            default -> "";
        };
    }

    private String fullName(PatientSummaryModel p) {
        String first = p.firstName() != null ? p.firstName().trim() : "";
        String last = p.lastName() != null ? p.lastName().trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? "—" : combined;
    }

    private String safe(String value) {
        return value != null && !value.isBlank() ? value : "—";
    }
}
