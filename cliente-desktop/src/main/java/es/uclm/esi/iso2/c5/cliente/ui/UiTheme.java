package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.Color;
import java.awt.Font;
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
    public static final Font FONT_BUTTON = FONT_BASE.deriveFont(Font.BOLD, 15f);
    public static final Font FONT_SECTION = FONT_BASE.deriveFont(Font.BOLD, 16f);

    private UiTheme() {
    }

    private static Font createBaseFont() {
        Font font = UIManager.getFont("Label.font");
        return font != null
                ? font.deriveFont(14f)
                : new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    }
}
