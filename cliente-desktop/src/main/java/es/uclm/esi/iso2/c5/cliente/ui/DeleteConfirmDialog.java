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
import javax.swing.JTextArea;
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
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.KeyEvent;

/**
 * Diálogo modal para confirmación de eliminación de rol (réplica fiel de la vista web).
 */
public class DeleteConfirmDialog extends JDialog {

    private final RoleModel role;
    private final Runnable onConfirm;

    public DeleteConfirmDialog(Frame owner, RoleModel role, Runnable onConfirm) {
        super(owner, "Confirmar eliminación", true);
        this.role = role;
        this.onConfirm = onConfirm;

        buildUi();
        pack();
        setResizable(false);
        setMinimumSize(new Dimension(520, 260));
        setSize(540, 280);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(22, 24, 20, 24));

        // Cabecera con icono de warning rojo
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        JLabel warningIcon = new JLabel("⚠");
        warningIcon.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        warningIcon.setForeground(new Color(0xDC2626)); // Rojo carmesí
        left.add(warningIcon);

        JLabel title = new JLabel("Confirmar eliminación");
        title.setFont(UiTheme.FONT_TITLE.deriveFont(18f));
        title.setForeground(UiTheme.TEXT);
        left.add(title);
        header.add(left, BorderLayout.WEST);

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

        // Cuerpo con pregunta y texto de advertencia
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 8, 16, 8));

        JLabel question = new JLabel("¿Está seguro de que desea eliminar el rol " + role.name() + "?");
        question.setFont(UiTheme.FONT_BOLD.deriveFont(15f));
        question.setForeground(UiTheme.TEXT);
        question.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(question);
        body.add(Box.createVerticalStrut(12));

        JTextArea warningText = new JTextArea(
                "Esta acción es irreversible y eliminará todos los vínculos de permisos del rol. "
                        + "No se pueden eliminar roles protegidos del sistema ni roles asignados a usuarios activos.");
        warningText.setEditable(false);
        warningText.setFocusable(false);
        warningText.setOpaque(false);
        warningText.setLineWrap(true);
        warningText.setWrapStyleWord(true);
        warningText.setFont(UiTheme.FONT_BASE.deriveFont(13f));
        warningText.setForeground(UiTheme.TEXT_MUTED);
        warningText.setBorder(BorderFactory.createEmptyBorder());
        warningText.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(warningText);

        content.add(body, BorderLayout.CENTER);

        // Footer con Cancelar y Eliminar Rol
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setOpaque(false);
        footer.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(8, 0, 0, 0)));

        JButton cancelBtn = RoundedButton.secondary("Cancelar");
        cancelBtn.setPreferredSize(new Dimension(110, 38));
        cancelBtn.addActionListener(e -> dispose());
        footer.add(cancelBtn);

        JButton deleteBtn = RoundedButton.danger("Eliminar Rol");
        deleteBtn.setPreferredSize(new Dimension(140, 38));
        deleteBtn.addActionListener(e -> {
            dispose();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        footer.add(deleteBtn);

        content.add(footer, BorderLayout.SOUTH);

        // Esc para cancelar
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(content);
    }
}
