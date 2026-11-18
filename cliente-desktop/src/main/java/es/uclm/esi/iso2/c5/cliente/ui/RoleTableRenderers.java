package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.RoleModel;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Consumer;

/**
 * Renderers de celdas y editor de acciones para la tabla de roles Swing.
 */
public final class RoleTableRenderers {

    private RoleTableRenderers() {
    }

    /**
     * Componente gráfico que pinta una píldora (badge / pill) con esquinas redondeadas.
     */
    public static class PillBadge extends JLabel {
        private final Color bgColor;
        private final Color fgColor;

        public PillBadge(String text, Color bgColor, Color fgColor) {
            super(text);
            this.bgColor = bgColor;
            this.fgColor = fgColor;
            setOpaque(false);
            setForeground(fgColor);
            setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 12, 12);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public static class StatusCellRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));

        public StatusCellRenderer() {
            panel.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            panel.removeAll();
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);

            boolean active = Boolean.TRUE.equals(value);
            Color bg = active ? new Color(0xDCFCE7) : new Color(0xF3F4F6);
            Color fg = active ? new Color(0x15803D) : new Color(0x4B5563);
            panel.add(new PillBadge(active ? "Activo" : "Inactivo", bg, fg));

            return panel;
        }
    }

    public static class TypeCellRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));

        public TypeCellRenderer() {
            panel.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            panel.removeAll();
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);

            String text = value != null ? value.toString() : "Personalizado";
            Color bg = new Color(0xF3E8FF);
            Color fg = new Color(0x7E22CE);
            panel.add(new PillBadge(text, bg, fg));

            return panel;
        }
    }

    public static class PermissionsCellRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));

        public PermissionsCellRenderer() {
            panel.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            panel.removeAll();
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);

            int count = value instanceof Number ? ((Number) value).intValue() : 0;
            String text = count == 1 ? "1 permiso" : count + " permisos";
            Color bg = new Color(0xDBEAFE);
            Color fg = new Color(0x1D4ED8);
            panel.add(new PillBadge(text, bg, fg));

            return panel;
        }
    }

    public static class ActionsCellRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        private final JButton editBtn = createActionButton("✏", new Color(0xEFF6FF), new Color(0x2563EB));
        private final JButton deleteBtn = createActionButton("🗑", new Color(0xFEF2F2), new Color(0xDC2626));

        public ActionsCellRenderer() {
            panel.setOpaque(true);
            panel.add(editBtn);
            panel.add(deleteBtn);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            RoleModel role = value instanceof RoleModel ? (RoleModel) value : null;
            if (role != null) {
                deleteBtn.setEnabled(!role.isProtected() && !"ROLE_ADMIN".equalsIgnoreCase(role.name()));
            }
            return panel;
        }
    }

    public static class ActionsCellEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        private final JButton editBtn = createActionButton("✏", new Color(0xEFF6FF), new Color(0x2563EB));
        private final JButton deleteBtn = createActionButton("🗑", new Color(0xFEF2F2), new Color(0xDC2626));
        private RoleModel currentRole;

        public ActionsCellEditor(Consumer<RoleModel> onEdit, Consumer<RoleModel> onDelete) {
            panel.setOpaque(true);
            panel.setBackground(Color.WHITE);

            editBtn.addActionListener(e -> {
                fireEditingStopped();
                if (currentRole != null && onEdit != null) {
                    onEdit.accept(currentRole);
                }
            });

            deleteBtn.addActionListener(e -> {
                fireEditingStopped();
                if (currentRole != null && onDelete != null) {
                    onDelete.accept(currentRole);
                }
            });

            panel.add(editBtn);
            panel.add(deleteBtn);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            currentRole = value instanceof RoleModel ? (RoleModel) value : null;
            if (currentRole != null) {
                deleteBtn.setEnabled(!currentRole.isProtected() && !"ROLE_ADMIN".equalsIgnoreCase(currentRole.name()));
            }
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return currentRole;
        }
    }

    private static JButton createActionButton(String icon, Color bg, Color fg) {
        JButton btn = new JButton(icon);
        btn.setPreferredSize(new Dimension(32, 28));
        btn.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createLineBorder(bg.darker(), 1, true));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
