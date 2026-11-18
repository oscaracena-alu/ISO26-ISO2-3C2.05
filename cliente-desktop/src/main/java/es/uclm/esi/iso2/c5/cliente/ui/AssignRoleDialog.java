package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.RoleModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import java.util.function.BiConsumer;

/**
 * Diálogo modal para la asignación de un rol a un usuario (PUT /api/v1/users/{id}/role).
 */
public class AssignRoleDialog extends JDialog {

    private final RoleModel role;
    private final BiConsumer<Long, Long> onAssignSubmit;
    private JTextField userIdField;

    public AssignRoleDialog(Frame owner, RoleModel role, BiConsumer<Long, Long> onAssignSubmit) {
        super(owner, "Asignar Rol a Usuario", true);
        this.role = role;
        this.onAssignSubmit = onAssignSubmit;

        buildUi();
        pack();
        setResizable(false);
        setMinimumSize(new Dimension(480, 260));
        setSize(500, 270);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(22, 24, 18, 24));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Asignar Rol a Usuario");
        title.setFont(UiTheme.FONT_TITLE.deriveFont(18f));
        title.setForeground(UiTheme.TEXT);
        header.add(title, BorderLayout.WEST);

        JButton closeBtn = new JButton("✕");
        closeBtn.setFont(UiTheme.FONT_BOLD);
        closeBtn.setForeground(UiTheme.TEXT_MUTED);
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());
        header.add(closeBtn, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 4, 16, 4));

        JLabel info = new JLabel("Rol a asignar: " + (role != null ? role.name() : ""));
        info.setFont(UiTheme.FONT_BOLD.deriveFont(14f));
        info.setForeground(UiTheme.PRIMARY_HOVER);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(info);
        body.add(Box.createVerticalStrut(12));

        JLabel userLabel = new JLabel("ID del Usuario *");
        userLabel.setFont(UiTheme.FONT_LABEL);
        userLabel.setForeground(UiTheme.TEXT);
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(userLabel);
        body.add(Box.createVerticalStrut(6));

        userIdField = new JTextField();
        userIdField.setFont(UiTheme.FONT_BASE);
        userIdField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        userIdField.setPreferredSize(new Dimension(440, 38));
        userIdField.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)));
        userIdField.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(userIdField);

        content.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setOpaque(false);
        footer.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(8, 0, 0, 0)));

        JButton cancelBtn = RoundedButton.secondary("Cancelar");
        cancelBtn.setPreferredSize(new Dimension(100, 36));
        cancelBtn.addActionListener(e -> dispose());
        footer.add(cancelBtn);

        JButton assignBtn = RoundedButton.primary("Asignar Rol");
        assignBtn.setPreferredSize(new Dimension(130, 36));
        assignBtn.addActionListener(e -> handleAssign());
        footer.add(assignBtn);

        content.add(footer, BorderLayout.SOUTH);

        // Esc para cancelar
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(content);
    }

    private void handleAssign() {
        String text = userIdField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            long userId = Long.parseLong(text);
            dispose();
            if (onAssignSubmit != null && role != null) {
                onAssignSubmit.accept(userId, role.id());
            }
        } catch (NumberFormatException ignored) {
            userIdField.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.ERROR_TEXT, 1, true),
                    new EmptyBorder(6, 12, 6, 12)));
        }
    }
}
