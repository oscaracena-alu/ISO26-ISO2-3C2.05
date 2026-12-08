package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import javax.swing.UIManager;

/**
 * Paleta y tipografías compartidas por las vistas Swing. Se inspira en los
 * colores del cliente web para mantener una identidad visual coherente.
 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x0284C7);
    public static final Color PRIMARY_HOVER = new Color(0x0369A1);
    public static final Color BACKGROUND = new Color(0xF1F5F9);
    public static final Color CARD_BACKGROUND = Color.WHITE;
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color TEXT_MUTED = new Color(0x64748B);
    public static final Color BORDER = new Color(0xCBD5E1);
    public static final Color HEADER_BG = new Color(0xE0F2FE);

    public static final Color ERROR_BG = new Color(0xFEF2F2);
    public static final Color ERROR_TEXT = new Color(0xB91C1C);
    public static final Color ERROR_BORDER = new Color(0xFECACA);

    public static final Color WARNING_BG = new Color(0xFFFBEB);
    public static final Color WARNING_TEXT = new Color(0xB45309);
    public static final Color WARNING_BORDER = new Color(0xFDE68A);

    public static final Color SUCCESS_BG = new Color(0xECFDF5);
    public static final Color SUCCESS_TEXT = new Color(0x047857);
    public static final Color SUCCESS_BORDER = new Color(0xA7F3D0);

    public static final Font FONT_BASE = createBaseFont();
    public static final Font FONT_SMALL = FONT_BASE.deriveFont(12f);
    public static final Font FONT_BOLD = FONT_BASE.deriveFont(Font.BOLD);
    public static final Font FONT_LABEL = FONT_BASE.deriveFont(Font.BOLD, 13f);
    public static final Font FONT_TITLE = FONT_BASE.deriveFont(Font.BOLD, 22f);
    public static final Font FONT_SUBTITLE = FONT_BASE.deriveFont(14f);
    public static final Font FONT_BUTTON = FONT_BASE.deriveFont(Font.BOLD, 13.5f);
    public static final Font FONT_SECTION = FONT_BASE.deriveFont(Font.BOLD, 16f);

    public static final Font FONT_ICONS = loadIconFont();

    // Nombres oficiales de glifos / ligaduras de Google Material Symbols Outlined
    public static final String ICON_ADMIN_PANEL = "admin_panel_settings";
    public static final String ICON_SHIELD = "shield";
    public static final String ICON_HOSPITAL = "local_hospital";
    public static final String ICON_HOME = "home";
    public static final String ICON_CHEVRON_RIGHT = "chevron_right";
    public static final String ICON_ADD = "add";
    public static final String ICON_ADD_CIRCLE = "add_circle";
    public static final String ICON_EDIT = "edit";
    public static final String ICON_DELETE = "delete";
    public static final String ICON_REFRESH = "refresh";
    public static final String ICON_PERSON_ADD = "person_add";
    public static final String ICON_ARROW_BACK = "arrow_back";
    public static final String ICON_LOGOUT = "logout";
    public static final String ICON_CLOSE = "close";
    public static final String ICON_WARNING = "warning";
    public static final String ICON_SEARCH = "search";
    public static final String ICON_IMAGE = "image";

    private UiTheme() {
    }

    private static Font createBaseFont() {
        Font font = UIManager.getFont("Label.font");
        return font != null
                ? font.deriveFont(14f)
                : new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    }

    private static Font loadIconFont() {
        try (InputStream is = UiTheme.class.getResourceAsStream("/fonts/MaterialSymbolsOutlined.ttf")) {
            if (is != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, is);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return font;
            }
        } catch (Exception ex) {
            // Fallback silencioso a fuente estándar si el entorno gráfico no soporta carga dinámica
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    }
}
