package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Icono vectorial sencillo de hospital (cruz sanitaria sobre fondo azul).
 * Evita depender de ficheros de imagen o fuentes de iconos externas.
 */
public final class HospitalIcon implements Icon {

    private final int size;

    public HospitalIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.HEADER_BG);
            g2.fillRoundRect(x, y, size, size, size / 3, size / 3);

            g2.setColor(UiTheme.PRIMARY);
            int bar = Math.max(3, size / 5);
            int centerX = x + size / 2;
            int centerY = y + size / 2;
            g2.fillRoundRect(centerX - bar / 2, y + size / 4, bar, size / 2, bar, bar);
            g2.fillRoundRect(x + size / 4, centerY - bar / 2, size / 2, bar, bar, bar);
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
