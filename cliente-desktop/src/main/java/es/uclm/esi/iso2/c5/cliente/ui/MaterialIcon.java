package es.uclm.esi.iso2.c5.cliente.ui;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;

/**
 * Icono Swing que dibuja un glifo vectorial de Google Material Symbols Outlined.
 * Utiliza ligaduras tipográficas OpenType (ej. "admin_panel_settings", "add_circle", "edit")
 * para garantizar fidelidad 100% idéntica al renderizado del cliente web.
 */
public final class MaterialIcon implements Icon {

    private final String iconName;
    private final int size;
    private final Color color;

    public MaterialIcon(String iconName, int size, Color color) {
        this.iconName = iconName;
        this.size = size;
        this.color = color;
    }

    public MaterialIcon(String iconName, int size) {
        this(iconName, size, null);
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        if (iconName == null || iconName.isEmpty()) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Font font = UiTheme.FONT_ICONS.deriveFont((float) size);
            FontRenderContext frc = g2.getFontRenderContext();
            TextLayout layout = new TextLayout(iconName, font, frc);

            Color paintColor;
            if (c != null && !c.isEnabled()) {
                paintColor = new Color(0x94A3B8);
            } else if (color != null) {
                paintColor = color;
            } else if (c != null) {
                paintColor = c.getForeground();
            } else {
                paintColor = UiTheme.TEXT;
            }
            g2.setColor(paintColor);

            Rectangle2D bounds = layout.getBounds();
            float textX = (float) (x + (size - bounds.getWidth()) / 2.0 - bounds.getX());
            float textY = (float) (y + (size - bounds.getHeight()) / 2.0 - bounds.getY());
            layout.draw(g2, textX, textY);
        } catch (Exception ex) {
            // Si la tipografía o ligadura no pudiese resolverse, silenciar error
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
