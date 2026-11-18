package es.uclm.esi.iso2.c5.cliente.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTableModelTest {

    private RoleTableModel model;
    private PermissionModel perm1;
    private PermissionModel perm2;
    private RoleModel adminRole;
    private RoleModel doctorRole;
    private RoleModel inactiveRole;

    @BeforeEach
    void setUp() {
        model = new RoleTableModel();
        perm1 = new PermissionModel(1L, "ROLES_GESTION", "Gestión de roles", "SISTEMA");
        perm2 = new PermissionModel(2L, "PRESCRIPCION_CREAR", "Crear prescripción", "CLINICO");

        adminRole = new RoleModel(1L, "ROLE_ADMIN", "Administrador del sistema", true, true, List.of(perm1, perm2));
        doctorRole = new RoleModel(2L, "ROLE_MEDICO", "Médico facultativo", true, false, List.of(perm2));
        inactiveRole = new RoleModel(3L, "ROLE_TEST", "Rol inactivo de prueba", false, false, List.of(perm1));
    }

    @Test
    @DisplayName("Inicialmente la tabla está vacía y con 6 columnas")
    void initialTableState() {
        assertEquals(0, model.getRowCount());
        assertEquals(6, model.getColumnCount());
        assertEquals(RoleTableModel.StatusFilter.ALL, model.getCurrentFilter());
        assertEquals("NOMBRE DEL ROL", model.getColumnName(0));
        assertEquals("DESCRIPCIÓN", model.getColumnName(1));
        assertEquals("ESTADO", model.getColumnName(2));
        assertEquals("TIPO", model.getColumnName(3));
        assertEquals("PERMISOS", model.getColumnName(4));
        assertEquals("ACCIONES", model.getColumnName(5));
    }

    @Test
    @DisplayName("setRoles carga y notifica la lista completa de roles")
    void setRolesPopulatesModel() {
        model.setRoles(List.of(adminRole, doctorRole, inactiveRole));

        assertEquals(3, model.getRowCount());
        assertEquals(3, model.getTotalRolesCount());
        assertEquals(3, model.getDisplayedRolesCount());

        assertSame(adminRole, model.getRoleAt(0));
        assertSame(doctorRole, model.getRoleAt(1));
        assertSame(inactiveRole, model.getRoleAt(2));
        assertNull(model.getRoleAt(3));
        assertNull(model.getRoleAt(-1));
    }

    @Test
    @DisplayName("Valores devueltos por celda tipada")
    void cellValuesMatchRoleAttributes() {
        model.setRoles(List.of(adminRole));

        assertEquals("ROLE_ADMIN", model.getValueAt(0, 0));
        assertEquals("Administrador del sistema", model.getValueAt(0, 1));
        assertEquals(Boolean.TRUE, model.getValueAt(0, 2));
        assertEquals("Sistema", model.getValueAt(0, 3));
        assertEquals(2, model.getValueAt(0, 4));
        assertSame(adminRole, model.getValueAt(0, 5));
        assertNull(model.getValueAt(0, 6));
    }

    @Test
    @DisplayName("Filtrado por roles activos únicamente")
    void filterByActiveRoles() {
        model.setRoles(List.of(adminRole, doctorRole, inactiveRole));

        model.setFilter(RoleTableModel.StatusFilter.ACTIVE);

        assertEquals(2, model.getRowCount());
        assertEquals(3, model.getTotalRolesCount());
        assertEquals(2, model.getDisplayedRolesCount());
        assertSame(adminRole, model.getRoleAt(0));
        assertSame(doctorRole, model.getRoleAt(1));
    }

    @Test
    @DisplayName("Filtrado por roles inactivos únicamente")
    void filterByInactiveRoles() {
        model.setRoles(List.of(adminRole, doctorRole, inactiveRole));

        model.setFilter(RoleTableModel.StatusFilter.INACTIVE);

        assertEquals(1, model.getRowCount());
        assertEquals(3, model.getTotalRolesCount());
        assertEquals(1, model.getDisplayedRolesCount());
        assertSame(inactiveRole, model.getRoleAt(0));
    }

    @Test
    @DisplayName("Restablecer filtro a TODOS los roles")
    void resetFilterToAll() {
        model.setRoles(List.of(adminRole, doctorRole, inactiveRole));
        model.setFilter(RoleTableModel.StatusFilter.INACTIVE);
        assertEquals(1, model.getRowCount());

        model.setFilter(RoleTableModel.StatusFilter.ALL);
        assertEquals(3, model.getRowCount());
    }

    @Test
    @DisplayName("Solo la columna de acciones es interactiva")
    void onlyActionsColumnIsEditable() {
        assertFalse(model.isCellEditable(0, 0));
        assertFalse(model.isCellEditable(0, 1));
        assertFalse(model.isCellEditable(0, 2));
        assertFalse(model.isCellEditable(0, 3));
        assertFalse(model.isCellEditable(0, 4));
        assertTrue(model.isCellEditable(0, 5));
    }
}
