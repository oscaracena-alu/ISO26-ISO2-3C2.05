package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;

/**
 * Botón moderno y plano con esquinas redondeadas, estados normal, hover, pulsado y deshabilitado.
 * Utiliza BasicButtonUI para evitar los degradados y bordes biselados 3D de temas del SO como GTK o Metal.
 */
public final class RoundedButton extends JButton {

    private final Color normal;
    private final Color hover;
    private final Color pressed;
    private final Color disabled;
    private final Color borderColor;
    private final int arc;

    public RoundedButton(String text,
                         Color normal,
                         Color hover,
                         Color pressed,
                         Color disabled,
                         Color foreground,
                         Color borderColor,
                         int arc) {
        super(text);
        this.normal = normal;
        this.hover = hover;
        this.pressed = pressed;
        this.disabled = disabled;
        this.borderColor = borderColor;
        this.arc = arc;

        setUI(new BasicButtonUI());
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setForeground(foreground);
        setFont(UiTheme.FONT_BUTTON);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(0, 14, 0, 14));
    }

    public static RoundedButton primary(String text) {
        return primary(text, null);
    }

    public static RoundedButton primary(String text, Icon icon) {
        RoundedButton btn = new RoundedButton(text,
                UiTheme.PRIMARY,
                UiTheme.PRIMARY_HOVER,
                UiTheme.PRIMARY_HOVER.darker(),
                new Color(0x94A3B8),
                Color.WHITE,
                null,
                10);
        if (icon != null) {
            btn.setIcon(icon);
            btn.setIconTextGap(8);
        }
        return btn;
    }

    public static RoundedButton secondary(String text) {
        return secondary(text, null);
    }

    public static RoundedButton secondary(String text, Icon icon) {
        RoundedButton btn = new RoundedButton(text,
                new Color(0xF8FAFC),
                new Color(0xF1F5F9),
                new Color(0xE2E8F0),
                new Color(0xF1F5F9),
                UiTheme.TEXT,
                UiTheme.BORDER,
                8);
        if (icon != null) {
            btn.setIcon(icon);
            btn.setIconTextGap(8);
        }
        return btn;
    }

    public static RoundedButton lightBlue(String text, Icon icon) {
        RoundedButton btn = new RoundedButton(text,
                new Color(0xE0F2FE),
                new Color(0xBAE6FD),
                new Color(0x7DD3FC),
                new Color(0xE2E8F0),
                UiTheme.PRIMARY,
                new Color(0xBAE6FD),
                8);
        if (icon != null) {
            btn.setIcon(icon);
            btn.setIconTextGap(8);
        }
        return btn;
    }

    public static RoundedButton danger(String text) {
        return danger(text, null);
    }

    public static RoundedButton danger(String text, Icon icon) {
        RoundedButton btn = new RoundedButton(text,
                new Color(0xDC2626),
                new Color(0xB91C1C),
                new Color(0x991B1B),
                new Color(0xFCA5A5),
                Color.WHITE,
                null,
                10);
        if (icon != null) {
            btn.setIcon(icon);
            btn.setIconTextGap(8);
        }
        return btn;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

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

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(graphics);
    }
}
