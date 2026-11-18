package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Diálogo modal para alta y edición de roles (réplica fiel de la vista web).
 */
public class RoleDialog extends JDialog {

    private final RoleModel roleToEdit;
    private final List<PermissionModel> allPermissions;
    private final Consumer<RoleCreateRequest> onCreateSubmit;
    private final BiConsumer<Long, RoleUpdateRequest> onUpdateSubmit;

    private JTextField nameField;
    private JTextArea descriptionArea;
    private JLabel charCounterLabel;
    private JCheckBox activeCheckBox;
    private final Map<Long, JCheckBox> permissionCheckBoxes = new HashMap<>();

    public RoleDialog(Frame owner,
                      RoleModel roleToEdit,
                      List<PermissionModel> allPermissions,
                      Consumer<RoleCreateRequest> onCreateSubmit,
                      BiConsumer<Long, RoleUpdateRequest> onUpdateSubmit) {
        super(owner, roleToEdit == null ? "Nuevo Rol" : "Editar Rol: " + roleToEdit.name(), true);
        this.roleToEdit = roleToEdit;
        this.allPermissions = allPermissions != null ? allPermissions : Collections.emptyList();
        this.onCreateSubmit = onCreateSubmit;
        this.onUpdateSubmit = onUpdateSubmit;

        buildUi();
        pack();
        setMinimumSize(new Dimension(680, 620));
        setSize(720, 680);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(24, 28, 20, 28));

        // Cabecera del modal
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel(roleToEdit == null ? "Nuevo Rol" : "Editar Rol: " + roleToEdit.name());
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

        // Cuerpo del formulario con Scroll
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 0, 16, 0));

        // 1. Nombre del Rol
        JLabel nameLabel = new JLabel("Nombre del Rol *");
        nameLabel.setFont(UiTheme.FONT_LABEL);
        nameLabel.setForeground(UiTheme.TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(nameLabel);
        body.add(Box.createVerticalStrut(6));

        nameField = new JTextField();
        nameField.setFont(UiTheme.FONT_BASE);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        nameField.setPreferredSize(new Dimension(600, 38));
        nameField.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (roleToEdit != null) {
            nameField.setText(roleToEdit.name());
            nameField.setEditable(false);
            nameField.setBackground(new Color(0xF8FAFC));
        }
        body.add(nameField);

        JLabel nameHelp = new JLabel("Debe comenzar por ROLE_ en mayúsculas, dígitos o guiones bajos (3-50 caracteres).");
        nameHelp.setFont(UiTheme.FONT_SMALL);
        nameHelp.setForeground(UiTheme.TEXT_MUTED);
        nameHelp.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(Box.createVerticalStrut(4));
        body.add(nameHelp);
        body.add(Box.createVerticalStrut(14));

        // 2. Descripción
        JLabel descLabel = new JLabel("Descripción");
        descLabel.setFont(UiTheme.FONT_LABEL);
        descLabel.setForeground(UiTheme.TEXT);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(descLabel);
        body.add(Box.createVerticalStrut(6));

        descriptionArea = new JTextArea(3, 20);
        descriptionArea.setFont(UiTheme.FONT_BASE);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(8, 12, 8, 12)));
        if (roleToEdit != null && roleToEdit.description() != null) {
            descriptionArea.setText(roleToEdit.description());
        }

        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        descScroll.setPreferredSize(new Dimension(600, 80));
        descScroll.setBorder(null);
        body.add(descScroll);

        JPanel counterPanel = new JPanel(new BorderLayout());
        counterPanel.setOpaque(false);
        counterPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        counterPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descHelp = new JLabel("Máximo 255 caracteres.");
        descHelp.setFont(UiTheme.FONT_SMALL);
        descHelp.setForeground(UiTheme.TEXT_MUTED);
        counterPanel.add(descHelp, BorderLayout.WEST);

        charCounterLabel = new JLabel(descriptionArea.getText().length() + " / 255");
        charCounterLabel.setFont(UiTheme.FONT_SMALL);
        charCounterLabel.setForeground(UiTheme.TEXT_MUTED);
        counterPanel.add(charCounterLabel, BorderLayout.EAST);

        descriptionArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateCount(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateCount(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateCount(); }
            private void updateCount() {
                int len = descriptionArea.getText().length();
                charCounterLabel.setText(len + " / 255");
                if (len > 255) {
                    charCounterLabel.setForeground(UiTheme.ERROR_TEXT);
                } else {
                    charCounterLabel.setForeground(UiTheme.TEXT_MUTED);
                }
            }
        });

        body.add(Box.createVerticalStrut(4));
        body.add(counterPanel);
        body.add(Box.createVerticalStrut(14));

        // 3. Checkbox Activo
        activeCheckBox = new JCheckBox("Rol activo en el sistema");
        activeCheckBox.setFont(UiTheme.FONT_BASE);
        activeCheckBox.setForeground(UiTheme.TEXT);
        activeCheckBox.setOpaque(false);
        activeCheckBox.setSelected(roleToEdit == null || roleToEdit.active());
        activeCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(activeCheckBox);
        body.add(Box.createVerticalStrut(16));

        // 4. Checklist de Permisos agrupados por módulo
        JPanel permHeader = new JPanel(new BorderLayout());
        permHeader.setOpaque(false);
        permHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        permHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel permTitlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        permTitlePanel.setOpaque(false);
        JLabel permTitle = new JLabel("Permisos asignados *");
        permTitle.setFont(UiTheme.FONT_LABEL);
        permTitle.setForeground(UiTheme.TEXT);
        permTitlePanel.add(permTitle);
        permHeader.add(permTitlePanel, BorderLayout.WEST);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        quickActions.setOpaque(false);
        JLabel selectAll = createLinkButton("Seleccionar todos", () -> setAllPermissionsChecked(true));
        JLabel separator = new JLabel("·");
        separator.setForeground(UiTheme.TEXT_MUTED);
        JLabel deselectAll = createLinkButton("Deseleccionar", () -> setAllPermissionsChecked(false));
        quickActions.add(selectAll);
        quickActions.add(separator);
        quickActions.add(deselectAll);
        permHeader.add(quickActions, BorderLayout.EAST);

        body.add(permHeader);

        JLabel permSub = new JLabel("Debe seleccionar al menos un permiso para el rol.");
        permSub.setFont(UiTheme.FONT_SMALL);
        permSub.setForeground(UiTheme.TEXT_MUTED);
        permSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(Box.createVerticalStrut(2));
        body.add(permSub);
        body.add(Box.createVerticalStrut(10));

        // Panel de módulos de permisos con borde y scroll
        JPanel permissionsPanel = buildGroupedPermissionsPanel();
        JScrollPane permScroll = new JScrollPane(permissionsPanel);
        permScroll.setBorder(new LineBorder(UiTheme.BORDER, 1, true));
        permScroll.setPreferredSize(new Dimension(600, 220));
        permScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        permScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        permScroll.getVerticalScrollBar().setUnitIncrement(16);
        permScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(permScroll);

        content.add(body, BorderLayout.CENTER);

        // Barra inferior con Cancelar y Guardar
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footer.setOpaque(false);
        footer.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(10, 0, 0, 0)));

        JButton cancelBtn = RoundedButton.secondary("Cancelar");
        cancelBtn.setPreferredSize(new Dimension(110, 38));
        cancelBtn.addActionListener(e -> dispose());
        footer.add(cancelBtn);

        String actionText = roleToEdit == null ? "Crear Rol" : "Actualizar Rol";
        JButton submitBtn = RoundedButton.primary(actionText);
        submitBtn.setPreferredSize(new Dimension(150, 38));
        submitBtn.addActionListener(e -> handleSubmit());
        footer.add(submitBtn);

        content.add(footer, BorderLayout.SOUTH);

        // Esc para cerrar
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(content);
    }

    private JPanel buildGroupedPermissionsPanel() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(Color.WHITE);
        container.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Agrupar por módulo
        Map<String, List<PermissionModel>> grouped = new TreeMap<>();
        for (PermissionModel p : allPermissions) {
            String mod = p.module() != null && !p.module().isBlank() ? p.module().toUpperCase() : "GENERAL";
            grouped.computeIfAbsent(mod, k -> new ArrayList<>()).add(p);
        }

        for (Map.Entry<String, List<PermissionModel>> entry : grouped.entrySet()) {
            JPanel moduleCard = new JPanel(new BorderLayout());
            moduleCard.setBackground(new Color(0xF8FAFC));
            moduleCard.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.BORDER, 1, true),
                    new EmptyBorder(10, 14, 12, 14)));
            moduleCard.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel moduleTitle = new JLabel("MÓDULO: " + entry.getKey());
            moduleTitle.setFont(UiTheme.FONT_BOLD.deriveFont(12f));
            moduleTitle.setForeground(UiTheme.PRIMARY_HOVER);
            moduleCard.add(moduleTitle, BorderLayout.NORTH);

            JPanel checksGrid = new JPanel(new GridLayout(0, 2, 12, 8));
            checksGrid.setOpaque(false);
            checksGrid.setBorder(new EmptyBorder(8, 0, 0, 0));

            for (PermissionModel perm : entry.getValue()) {
                JPanel item = new JPanel();
                item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
                item.setOpaque(false);

                JCheckBox cb = new JCheckBox(perm.name());
                cb.setFont(UiTheme.FONT_BOLD.deriveFont(13f));
                cb.setForeground(UiTheme.TEXT);
                cb.setOpaque(false);

                if (roleToEdit != null && roleToEdit.hasPermission(perm.id())) {
                    cb.setSelected(true);
                }

                permissionCheckBoxes.put(perm.id(), cb);
                item.add(cb);

                JLabel keyLabel = new JLabel("    " + perm.key());
                keyLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
                keyLabel.setForeground(UiTheme.TEXT_MUTED);
                item.add(keyLabel);

                checksGrid.add(item);
            }

            moduleCard.add(checksGrid, BorderLayout.CENTER);
            container.add(moduleCard);
            container.add(Box.createVerticalStrut(10));
        }

        return container;
    }

    private void setAllPermissionsChecked(boolean checked) {
        for (JCheckBox cb : permissionCheckBoxes.values()) {
            cb.setSelected(checked);
        }
    }

    private JLabel createLinkButton(String text, Runnable action) {
        JLabel link = new JLabel(text);
        link.setFont(UiTheme.FONT_SMALL);
        link.setForeground(UiTheme.PRIMARY);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        return link;
    }

    private void handleSubmit() {
        List<Long> selectedIds = new ArrayList<>();
        for (Map.Entry<Long, JCheckBox> entry : permissionCheckBoxes.entrySet()) {
            if (entry.getValue().isSelected()) {
                selectedIds.add(entry.getKey());
            }
        }

        String name = nameField.getText().trim();
        String description = descriptionArea.getText().trim();
        boolean active = activeCheckBox.isSelected();

        if (roleToEdit == null) {
            if (onCreateSubmit != null) {
                onCreateSubmit.accept(new RoleCreateRequest(name, description, selectedIds));
            }
        } else {
            if (onUpdateSubmit != null) {
                onUpdateSubmit.accept(roleToEdit.id(), new RoleUpdateRequest(description, active, selectedIds));
            }
        }
    }
}
