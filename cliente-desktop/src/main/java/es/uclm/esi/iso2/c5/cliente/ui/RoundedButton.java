package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.JButton;

/**
 * Botón redondeado con estados normal, hover, pulsado y deshabilitado. Se usa
 * para mantener el mismo aspecto en todos los Look & Feel del sistema.
 */
public final class RoundedButton extends JButton {

    private final Color normal;
    private final Color hover;
    private final Color pressed;
    private final Color disabled;
    private final int arc;

    private RoundedButton(String text,
                          Color normal,
                          Color hover,
                          Color pressed,
                          Color disabled,
                          Color foreground,
                          int arc) {
        super(text);
        this.normal = normal;
        this.hover = hover;
        this.pressed = pressed;
        this.disabled = disabled;
        this.arc = arc;

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setForeground(foreground);
        setFont(UiTheme.FONT_BUTTON);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(0, 16, 0, 16));
    }

    public static RoundedButton primary(String text) {
        return new RoundedButton(text,
                UiTheme.PRIMARY,
                UiTheme.PRIMARY_HOVER,
                UiTheme.PRIMARY_HOVER.darker(),
                new Color(0x94A3B8),
                Color.WHITE,
                12);
    }

    public static RoundedButton secondary(String text) {
        return new RoundedButton(text,
                new Color(0xE0F2FE),
                new Color(0xBAE6FD),
                new Color(0x7DD3FC),
                new Color(0xE2E8F0),
                UiTheme.PRIMARY,
                10);
    }

    public static RoundedButton danger(String text) {
        return new RoundedButton(text,
                new Color(0xDC2626),
                new Color(0xB91C1C),
                new Color(0x991B1B),
                new Color(0xFCA5A5),
                Color.WHITE,
                10);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color background;
            if (!isEnabled()) {
                background = disabled;
            } else if (getModel().isPressed()) {
                background = pressed;
            } else if (getModel().isRollover()) {
                background = hover;
            } else {
                background = normal;
            }
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        } finally {
            g2.dispose();
        }
        super.paintComponent(graphics);
    }
}
