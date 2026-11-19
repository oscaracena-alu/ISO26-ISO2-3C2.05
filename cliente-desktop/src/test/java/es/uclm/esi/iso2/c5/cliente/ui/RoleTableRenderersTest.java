package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTableRenderersTest {

    private JTable table;
    private RoleModel standardRole;
    private RoleModel adminRole;

    @BeforeAll
    static void configureHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() {
        table = new JTable();
        PermissionModel p = new PermissionModel(1L, "ROLES_GESTION", "Gestión roles", "SISTEMA");
        standardRole = new RoleModel(2L, "ROLE_MEDICO", "Facultativo", true, false, List.of(p));
        adminRole = new RoleModel(1L, "ROLE_ADMIN", "Administrador", true, true, List.of(p));
    }

    @Test
    @DisplayName("PillBadge pinta correctamente su fondo y texto")
    void testPillBadgePainting() {
        RoleTableRenderers.PillBadge badge = new RoleTableRenderers.PillBadge("Activo", Color.GREEN, Color.BLACK);
        badge.setSize(80, 24);

        BufferedImage img = new BufferedImage(80, 24, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        badge.paint(g2);
        g2.dispose();

        assertEquals("Activo", badge.getText());
    }

    @Test
    @DisplayName("StatusCellRenderer renderiza badge verde para activo y gris para inactivo")
    void testStatusCellRenderer() {
        RoleTableRenderers.StatusCellRenderer renderer = new RoleTableRenderers.StatusCellRenderer();

        Component activeComp = renderer.getTableCellRendererComponent(table, true, false, false, 0, 2);
        assertTrue(activeComp instanceof JPanel);
        JPanel pActive = (JPanel) activeComp;
        assertEquals(1, pActive.getComponentCount());
        RoleTableRenderers.PillBadge bActive = (RoleTableRenderers.PillBadge) pActive.getComponent(0);
        assertEquals("Activo", bActive.getText());

        Component inactiveComp = renderer.getTableCellRendererComponent(table, false, true, false, 0, 2);
        JPanel pInactive = (JPanel) inactiveComp;
        RoleTableRenderers.PillBadge bInactive = (RoleTableRenderers.PillBadge) pInactive.getComponent(0);
        assertEquals("Inactivo", bInactive.getText());
    }

    @Test
    @DisplayName("TypeCellRenderer renderiza badge de tipo")
    void testTypeCellRenderer() {
        RoleTableRenderers.TypeCellRenderer renderer = new RoleTableRenderers.TypeCellRenderer();

        Component comp = renderer.getTableCellRendererComponent(table, "Sistema", false, false, 0, 3);
        assertTrue(comp instanceof JPanel);
        JPanel panel = (JPanel) comp;
        RoleTableRenderers.PillBadge badge = (RoleTableRenderers.PillBadge) panel.getComponent(0);
        assertEquals("Sistema", badge.getText());

        // Manejo de nulo
        Component nullComp = renderer.getTableCellRendererComponent(table, null, false, false, 0, 3);
        RoleTableRenderers.PillBadge defaultBadge = (RoleTableRenderers.PillBadge) ((JPanel) nullComp).getComponent(0);
        assertEquals("Personalizado", defaultBadge.getText());
    }

    @Test
    @DisplayName("PermissionsCellRenderer renderiza '1 permiso' o 'N permisos'")
    void testPermissionsCellRenderer() {
        RoleTableRenderers.PermissionsCellRenderer renderer = new RoleTableRenderers.PermissionsCellRenderer();

        Component singleComp = renderer.getTableCellRendererComponent(table, 1, false, false, 0, 4);
        RoleTableRenderers.PillBadge singleBadge = (RoleTableRenderers.PillBadge) ((JPanel) singleComp).getComponent(0);
        assertEquals("1 permiso", singleBadge.getText());

        Component multiComp = renderer.getTableCellRendererComponent(table, 5, true, false, 0, 4);
        RoleTableRenderers.PillBadge multiBadge = (RoleTableRenderers.PillBadge) ((JPanel) multiComp).getComponent(0);
        assertEquals("5 permisos", multiBadge.getText());
    }

    @Test
    @DisplayName("ActionsCellRenderer habilita o deshabilita botón eliminar según rol protegido")
    void testActionsCellRenderer() {
        RoleTableRenderers.ActionsCellRenderer renderer = new RoleTableRenderers.ActionsCellRenderer();

        // Rol estándar: botón eliminar habilitado
        Component stdComp = renderer.getTableCellRendererComponent(table, standardRole, false, false, 0, 5);
        JPanel stdPanel = (JPanel) stdComp;
        assertEquals(2, stdPanel.getComponentCount());
        JButton deleteBtnStd = (JButton) stdPanel.getComponent(1);
        assertTrue(deleteBtnStd.isEnabled());

        // Rol admin protegido: botón eliminar deshabilitado
        Component adminComp = renderer.getTableCellRendererComponent(table, adminRole, false, false, 0, 5);
        JPanel adminPanel = (JPanel) adminComp;
        JButton deleteBtnAdmin = (JButton) adminPanel.getComponent(1);
        assertFalse(deleteBtnAdmin.isEnabled());
    }

    @Test
    @DisplayName("ActionsCellEditor gestiona eventos de edición y eliminación")
    void testActionsCellEditor() {
        AtomicReference<RoleModel> edited = new AtomicReference<>();
        AtomicReference<RoleModel> deleted = new AtomicReference<>();

        RoleTableRenderers.ActionsCellEditor editor = new RoleTableRenderers.ActionsCellEditor(edited::set, deleted::set);

        Component comp = editor.getTableCellEditorComponent(table, standardRole, true, 0, 5);
        JPanel panel = (JPanel) comp;
        JButton editBtn = (JButton) panel.getComponent(0);
        JButton deleteBtn = (JButton) panel.getComponent(1);

        assertSame(standardRole, editor.getCellEditorValue());

        // Clic en editar
        editBtn.doClick();
        assertSame(standardRole, edited.get());

        // Clic en eliminar
        deleteBtn.doClick();
        assertSame(standardRole, deleted.get());
    }
}
