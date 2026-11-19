package es.uclm.esi.iso2.c5.cliente.ui;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiThemeAndComponentsTest {

    @BeforeAll
    static void configureHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    @Test
    @DisplayName("UiTheme define colores y tipografías consistentes")
    void testUiThemeConstants() {
        assertNotNull(UiTheme.PRIMARY);
        assertNotNull(UiTheme.PRIMARY_HOVER);
        assertNotNull(UiTheme.BACKGROUND);
        assertNotNull(UiTheme.CARD_BACKGROUND);
        assertNotNull(UiTheme.TEXT);
        assertNotNull(UiTheme.ERROR_BG);
        assertNotNull(UiTheme.WARNING_BG);
        assertNotNull(UiTheme.SUCCESS_BG);

        assertNotNull(UiTheme.FONT_BASE);
        assertNotNull(UiTheme.FONT_BOLD);
        assertNotNull(UiTheme.FONT_TITLE);
        assertNotNull(UiTheme.FONT_BUTTON);
    }

    @Test
    @DisplayName("RoundedButton renderiza variantes primary, secondary y danger")
    void testRoundedButtonVariants() {
        RoundedButton primary = RoundedButton.primary("Guardar");
        RoundedButton secondary = RoundedButton.secondary("Cancelar");
        RoundedButton danger = RoundedButton.danger("Eliminar");

        assertEquals("Guardar", primary.getText());
        assertEquals("Cancelar", secondary.getText());
        assertEquals("Eliminar", danger.getText());

        BufferedImage img = new BufferedImage(120, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();

        primary.setSize(120, 40);
        primary.paint(g2);

        secondary.setSize(120, 40);
        secondary.paint(g2);

        danger.setSize(120, 40);
        danger.paint(g2);

        // Estado deshabilitado
        primary.setEnabled(false);
        primary.paint(g2);

        // Con iconos
        MaterialIcon icon = new MaterialIcon(UiTheme.ICON_ADD, 16);
        RoundedButton withIcon = RoundedButton.primary("Añadir", icon);
        assertEquals(icon, withIcon.getIcon());
        withIcon.setSize(120, 40);
        withIcon.paint(g2);

        RoundedButton secWithIcon = RoundedButton.secondary("Secundario", icon);
        assertEquals(icon, secWithIcon.getIcon());

        RoundedButton danWithIcon = RoundedButton.danger("Peligro", icon);
        assertEquals(icon, danWithIcon.getIcon());

        g2.dispose();
    }

    @Test
    @DisplayName("MaterialIcon se inicializa y renderiza correctamente")
    void testMaterialIcon() {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        
        MaterialIcon icon = new MaterialIcon("admin_panel_settings", 24, UiTheme.PRIMARY);
        icon.paintIcon(null, g2, 0, 0);

        // Icono sin color explícito (usa componente)
        MaterialIcon defaultColorIcon = new MaterialIcon("home", 16);
        RoundedButton btn = RoundedButton.primary("Test");
        defaultColorIcon.paintIcon(btn, g2, 0, 0);

        // Componente deshabilitado
        btn.setEnabled(false);
        defaultColorIcon.paintIcon(btn, g2, 0, 0);

        assertEquals(24, icon.getIconWidth());
        assertEquals(24, icon.getIconHeight());

        g2.dispose();
    }
}
