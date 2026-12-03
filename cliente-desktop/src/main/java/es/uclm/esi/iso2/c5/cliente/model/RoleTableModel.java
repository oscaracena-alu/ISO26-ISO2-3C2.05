package es.uclm.esi.iso2.c5.cliente.model;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Modelo de tabla Swing para listar y filtrar roles (MVC Desktop).
 */
public class RoleTableModel extends AbstractTableModel {

    public enum StatusFilter {
        ALL("Todos los roles"),
        ACTIVE("Activos"),
        INACTIVE("Inactivos");

        private final String label;

        StatusFilter(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final String[] COLUMN_NAMES = {
            "NOMBRE DEL ROL",
            "DESCRIPCIÓN",
            "ESTADO",
            "TIPO",
            "PERMISOS",
            "ACCIONES"
    };

    private final List<RoleModel> allRoles = new ArrayList<>();
    private final List<RoleModel> displayedRoles = new ArrayList<>();
    private StatusFilter currentFilter = StatusFilter.ALL;

    public RoleTableModel() {
    }

    public synchronized void setRoles(List<RoleModel> roles) {
        allRoles.clear();
        if (roles != null) {
            allRoles.addAll(roles);
        }
        applyFilter();
    }

    public synchronized void setFilter(StatusFilter filter) {
        this.currentFilter = Objects.requireNonNullElse(filter, StatusFilter.ALL);
        applyFilter();
    }

    public StatusFilter getCurrentFilter() {
        return currentFilter;
    }

    private void applyFilter() {
        displayedRoles.clear();
        for (RoleModel role : allRoles) {
            boolean matches = switch (currentFilter) {
                case ALL -> true;
                case ACTIVE -> role.active();
                case INACTIVE -> !role.active();
            };
            if (matches) {
                displayedRoles.add(role);
            }
        }
        fireTableDataChanged();
    }

    public synchronized RoleModel getRoleAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < displayedRoles.size()) {
            return displayedRoles.get(rowIndex);
        }
        return null;
    }

    public synchronized int getTotalRolesCount() {
        return allRoles.size();
    }

    public synchronized int getDisplayedRolesCount() {
        return displayedRoles.size();
    }

    public synchronized List<RoleModel> getAllRoles() {
        return Collections.unmodifiableList(new ArrayList<>(allRoles));
    }

    public synchronized List<RoleModel> getDisplayedRoles() {
        return Collections.unmodifiableList(new ArrayList<>(displayedRoles));
    }

    @Override
    public int getRowCount() {
        return displayedRoles.size();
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
            case 0 -> String.class; // Nombre del rol
            case 1 -> String.class; // Descripción
            case 2 -> Boolean.class; // Estado (activo / inactivo)
            case 3 -> String.class; // Tipo (Sistema / Personalizado)
            case 4 -> Integer.class; // Número de permisos
            case 5 -> Object.class; // Botones de acción
            default -> Object.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        RoleModel role = getRoleAt(rowIndex);
        if (role == null) {
            return null;
        }

        return switch (columnIndex) {
            case 0 -> role.name();
            case 1 -> role.description() != null ? role.description() : "";
            case 2 -> role.active();
            case 3 -> role.typeDisplayName();
            case 4 -> role.permissionsCount();
            case 5 -> role;
            default -> null;
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return columnIndex == 5; // Solo la columna de acciones es interactiva
    }
}
