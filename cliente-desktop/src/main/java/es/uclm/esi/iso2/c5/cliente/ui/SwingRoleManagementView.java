package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleTableModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Vista gráfica Swing para la gestión de roles y permisos (RBAC).
 *
 * Réplica idéntica de la interfaz web (screenshots/web/admin-roles-dashboard.png):
 * - Cabecera blanca con logo hospital a la izquierda y perfil + «Cerrar sesión» celeste a la derecha.
 * - Migas de pan «Panel Principal › Roles y permisos».
 * - Tarjeta superior con badge admin_panel_settings y botón único «Nuevo Rol» (sin elipsis).
 * - Tarjeta de tabla con renderers de píldoras y botones de acción planos.
 */
public class SwingRoleManagementView extends JFrame implements RoleManagementView {

    private final SessionToken session;
    private final Runnable onBack;
    private final Runnable onLogout;

    private final RoleTableModel tableModel = new RoleTableModel();
    private JTable rolesTable;
    private JLabel countLabel;
    private JComboBox<RoleTableModel.StatusFilter> filterCombo;
    private JButton newRoleButton;

    private RoleDialog currentRoleDialog;

    // Handlers
    private Runnable refreshHandler;
    private Runnable createHandler;
    private Consumer<RoleModel> editHandler;
    private Consumer<RoleModel> deleteHandler;
    private Consumer<RoleTableModel.StatusFilter> filterHandler;
    private Consumer<RoleCreateRequest> saveNewHandler;
    private BiConsumer<Long, RoleUpdateRequest> saveUpdateHandler;

    public SwingRoleManagementView(SessionToken session, Runnable onBack) {
        this(session, onBack, null);
    }

    public SwingRoleManagementView(SessionToken session, Runnable onBack, Runnable onLogout) {
        super("Servicio de Radiodiagnóstico - Gestión de Roles y Permisos (RBAC)");
        this.session = Objects.requireNonNull(session, "session");
        this.onBack = onBack;
        this.onLogout = onLogout;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 600));
        buildUi();
        getContentPane().setPreferredSize(new Dimension(1280, 720));
        pack();
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        // Atajo F5 para refrescar
        root.registerKeyboardAction(e -> {
            if (refreshHandler != null) {
                refreshHandler.run();
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                new EmptyBorder(14, 32, 14, 32)));

        // IZQUIERDA: Badge del logo del hospital + Título y Subtítulo
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        JPanel brandBadge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0xE0F2FE));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.setColor(new Color(0xBAE6FD));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                } finally {
                    g2.dispose();
                }
            }
        };
        brandBadge.setOpaque(false);
        brandBadge.setPreferredSize(new Dimension(38, 38));
        brandBadge.add(new JLabel(new MaterialIcon("local_hospital", 22, UiTheme.PRIMARY)));
        brand.add(brandBadge);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hospital General");
        title.setFont(UiTheme.FONT_BOLD.deriveFont(16.5f));
        title.setForeground(UiTheme.TEXT);
        JLabel subtitle = new JLabel("Servicio de Radiodiagnóstico");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        brandText.add(title);
        brandText.add(subtitle);
        brand.add(brandText);
        header.add(brand, BorderLayout.WEST);

        // DERECHA: Perfil del usuario + Botón «Cerrar sesión» (idéntico a la web)
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel userName = new JLabel(session.name() != null ? session.name() : "Administrador General");
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(13.5f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel("Administrador · " + (session.role() != null ? session.role() : "ADMIN"));
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);
        userText.add(roleLabel);
        right.add(userText);

        JButton logoutBtn = RoundedButton.lightBlue("Cerrar sesión",
                new MaterialIcon("logout", 16, UiTheme.PRIMARY));
        logoutBtn.setPreferredSize(new Dimension(145, 36));
        logoutBtn.addActionListener(e -> logout());
        right.add(logoutBtn);

        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(14, 32, 20, 32));

        // 1. Migas de pan (Breadcrumbs)
        JPanel breadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        breadcrumb.setOpaque(false);
        breadcrumb.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton bcHome = new JButton("Panel Principal",
                new MaterialIcon("home", 16, UiTheme.PRIMARY));
        bcHome.setUI(new BasicButtonUI());
        bcHome.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        bcHome.setForeground(UiTheme.PRIMARY);
        bcHome.setContentAreaFilled(false);
        bcHome.setBorderPainted(false);
        bcHome.setFocusPainted(false);
        bcHome.setOpaque(false);
        bcHome.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bcHome.setMargin(new Insets(0, 0, 0, 0));
        bcHome.setIconTextGap(5);
        bcHome.addActionListener(e -> navigateBack());

        JLabel bcSep = new JLabel("›");
        bcSep.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        bcSep.setForeground(new Color(0x94A3B8));

        JLabel bcCurrent = new JLabel("Roles y permisos");
        bcCurrent.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        bcCurrent.setForeground(UiTheme.TEXT);

        breadcrumb.add(bcHome);
        breadcrumb.add(bcSep);
        breadcrumb.add(bcCurrent);
        body.add(breadcrumb);
        body.add(Box.createVerticalStrut(12));

        // 2. Tarjeta superior RBAC
        JPanel cardHeader = new JPanel(new BorderLayout(16, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(new Color(0xE2E8F0));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                } finally {
                    g2.dispose();
                }
            }
        };
        cardHeader.setOpaque(false);
        cardHeader.setBorder(new EmptyBorder(20, 24, 18, 24));
        cardHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        titlePanel.setOpaque(false);

        // Badge admin_panel_settings
        JPanel iconBadge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0xE0F2FE));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
            }
        };
        iconBadge.setOpaque(false);
        iconBadge.setPreferredSize(new Dimension(46, 46));
        iconBadge.add(new JLabel(new MaterialIcon("admin_panel_settings", 26, UiTheme.PRIMARY)));
        titlePanel.add(iconBadge);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        JLabel rbacTitle = new JLabel("Gestión de Roles y Permisos (RBAC)");
        rbacTitle.setFont(UiTheme.FONT_TITLE.deriveFont(20f));
        rbacTitle.setForeground(UiTheme.TEXT);
        JLabel rbacSubtitle = new JLabel("Administre los perfiles de acceso y asigne privilegios por módulo funcional.");
        rbacSubtitle.setFont(UiTheme.FONT_SUBTITLE.deriveFont(13.5f));
        rbacSubtitle.setForeground(UiTheme.TEXT_MUTED);
        textPanel.add(rbacTitle);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(rbacSubtitle);
        titlePanel.add(textPanel);
        cardHeader.add(titlePanel, BorderLayout.WEST);

        // Botón único «Nuevo Rol» con add_circle (dimensión 160x40 para eliminar elipsis)
        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topActions.setOpaque(false);

        newRoleButton = RoundedButton.primary("Nuevo Rol",
                new MaterialIcon("add_circle", 18, Color.WHITE));
        newRoleButton.setPreferredSize(new Dimension(160, 40));
        newRoleButton.addActionListener(e -> {
            if (createHandler != null) {
                createHandler.run();
            }
        });
        topActions.add(newRoleButton);
        cardHeader.add(topActions, BorderLayout.EAST);

        // Filtro de estado inferior con fina línea horizontal separadora
        JPanel filterBar = new JPanel(new BorderLayout());
        filterBar.setOpaque(false);
        filterBar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xE2E8F0)),
                new EmptyBorder(14, 0, 0, 0)));

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterLeft.setOpaque(false);
        JLabel filterLabel = new JLabel("Estado:");
        filterLabel.setFont(UiTheme.FONT_LABEL);
        filterLabel.setForeground(UiTheme.TEXT);
        filterLeft.add(filterLabel);

        filterCombo = new JComboBox<>(RoleTableModel.StatusFilter.values());
        filterCombo.setFont(UiTheme.FONT_BASE.deriveFont(13f));
        filterCombo.setPreferredSize(new Dimension(165, 34));
        filterCombo.setBackground(Color.WHITE);
        filterCombo.setForeground(UiTheme.TEXT);
        filterCombo.setOpaque(false);
        filterCombo.setFocusable(false);
        filterCombo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        try {
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(new Color(0x64748B));
                            int cx = getWidth() / 2 - 2;
                            int cy = getHeight() / 2 - 1;
                            int[] xPoints = {cx - 4, cx, cx + 4};
                            int[] yPoints = {cy - 2, cy + 3, cy - 2};
                            g2.fillPolygon(xPoints, yPoints, 3);
                        } finally {
                            g2.dispose();
                        }
                    }
                };
                btn.setUI(new BasicButtonUI());
                btn.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                btn.setOpaque(false);
                btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                return btn;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                // Sin fondo extra para evitar bordes o cajas internas
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 8, 8);
                    g2.setColor(new Color(0xCBD5E1));
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 8, 8);
                } finally {
                    g2.dispose();
                }
                hasFocus = false;
                if (!comboBox.isEditable()) {
                    paintCurrentValue(g, rectangleForCurrentValue(), false);
                }
            }
        });
        filterCombo.setBorder(new EmptyBorder(4, 10, 4, 6));
        filterCombo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(UiTheme.FONT_BASE.deriveFont(13f));
                if (index < 0) {
                    lbl.setOpaque(false);
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
                    lbl.setForeground(UiTheme.TEXT);
                } else {
                    lbl.setOpaque(true);
                    lbl.setBorder(new EmptyBorder(6, 12, 6, 12));
                    if (isSelected) {
                        lbl.setBackground(new Color(0xF1F5F9));
                        lbl.setForeground(UiTheme.PRIMARY);
                    } else {
                        lbl.setBackground(Color.WHITE);
                        lbl.setForeground(UiTheme.TEXT);
                    }
                }
                return lbl;
            }
        });
        filterCombo.addActionListener(e -> {
            RoleTableModel.StatusFilter f = (RoleTableModel.StatusFilter) filterCombo.getSelectedItem();
            tableModel.setFilter(f);
            updateCountLabel();
            if (filterHandler != null) {
                filterHandler.accept(f);
            }
        });
        filterLeft.add(filterCombo);
        filterBar.add(filterLeft, BorderLayout.WEST);

        countLabel = new JLabel("Mostrando 0 de 0 roles");
        countLabel.setFont(UiTheme.FONT_SMALL);
        countLabel.setForeground(UiTheme.TEXT_MUTED);
        filterBar.add(countLabel, BorderLayout.EAST);

        cardHeader.add(filterBar, BorderLayout.SOUTH);
        body.add(cardHeader);
        body.add(Box.createVerticalStrut(16));

        // 3. Tarjeta contenedora de la Tabla
        JPanel tableCard = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(new Color(0xE2E8F0));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                } finally {
                    g2.dispose();
                }
            }
        };
        tableCard.setOpaque(false);
        tableCard.setBorder(new EmptyBorder(12, 16, 16, 16));
        tableCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        rolesTable = new JTable(tableModel);
        rolesTable.setRowHeight(46);
        rolesTable.setFont(UiTheme.FONT_BASE);
        rolesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rolesTable.setSelectionBackground(new Color(0xF8FAFC));
        rolesTable.setSelectionForeground(UiTheme.TEXT);
        rolesTable.setGridColor(new Color(0xF1F5F9));
        rolesTable.setShowVerticalLines(false);
        rolesTable.setShowHorizontalLines(true);
        rolesTable.setIntercellSpacing(new Dimension(0, 1));

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setBackground(new Color(0xF8FAFC));
                label.setForeground(new Color(0x475569));
                label.setFont(UiTheme.FONT_LABEL.deriveFont(11.5f));
                label.setHorizontalAlignment(column <= 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
                label.setBorder(new CompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                        new EmptyBorder(0, column <= 1 ? 14 : 0, 0, 0)));
                return label;
            }
        };
        rolesTable.getTableHeader().setDefaultRenderer(headerRenderer);
        rolesTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        rolesTable.getTableHeader().setReorderingAllowed(false);

        rolesTable.getColumnModel().getColumn(0).setPreferredWidth(170); // Nombre
        rolesTable.getColumnModel().getColumn(1).setPreferredWidth(340); // Descripción
        rolesTable.getColumnModel().getColumn(2).setPreferredWidth(110); // Estado
        rolesTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Tipo
        rolesTable.getColumnModel().getColumn(4).setPreferredWidth(120); // Permisos
        rolesTable.getColumnModel().getColumn(5).setPreferredWidth(110); // Acciones

        DefaultTableCellRenderer boldRenderer = new DefaultTableCellRenderer();
        boldRenderer.setFont(UiTheme.FONT_BOLD);
        rolesTable.getColumnModel().getColumn(0).setCellRenderer(boldRenderer);

        rolesTable.getColumnModel().getColumn(2).setCellRenderer(new RoleTableRenderers.StatusCellRenderer());
        rolesTable.getColumnModel().getColumn(3).setCellRenderer(new RoleTableRenderers.TypeCellRenderer());
        rolesTable.getColumnModel().getColumn(4).setCellRenderer(new RoleTableRenderers.PermissionsCellRenderer());
        rolesTable.getColumnModel().getColumn(5).setCellRenderer(new RoleTableRenderers.ActionsCellRenderer());
        rolesTable.getColumnModel().getColumn(5).setCellEditor(new RoleTableRenderers.ActionsCellEditor(
                role -> {
                    if (editHandler != null) {
                        editHandler.accept(role);
                    }
                },
                role -> {
                    if (deleteHandler != null) {
                        deleteHandler.accept(role);
                    }
                }));

        // Menú contextual para acciones sobre la fila
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem editItem = new JMenuItem("Editar rol...",
                new MaterialIcon("edit", 16, UiTheme.TEXT));
        editItem.addActionListener(e -> {
            RoleModel selected = getSelectedRole();
            if (selected != null && editHandler != null) {
                editHandler.accept(selected);
            }
        });
        JMenuItem deleteItem = new JMenuItem("Eliminar rol...",
                new MaterialIcon("delete", 16, new Color(0xDC2626)));
        deleteItem.addActionListener(e -> {
            RoleModel selected = getSelectedRole();
            if (selected != null && deleteHandler != null) {
                deleteHandler.accept(selected);
            }
        });
        contextMenu.add(editItem);
        contextMenu.add(deleteItem);

        rolesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    showMenu(e);
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    showMenu(e);
                }
            }

            private void showMenu(MouseEvent e) {
                int row = rolesTable.rowAtPoint(e.getPoint());
                if (row >= 0) {
                    rolesTable.setRowSelectionInterval(row, row);
                    contextMenu.show(rolesTable, e.getX(), e.getY());
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(rolesTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        body.add(tableCard);

        return body;
    }

    private JPanel buildFooter() {
        JLabel footer = new JLabel("Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica · SESCAM");
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_MUTED);
        footer.setBorder(new EmptyBorder(10, 16, 12, 16));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xE2E8F0)));
        panel.add(footer, BorderLayout.CENTER);
        return panel;
    }

    private void navigateBack() {
        if (onBack != null) {
            onBack.run();
        }
    }

    private void logout() {
        int option = JOptionPane.showConfirmDialog(
                this,
                "¿Desea cerrar la sesión actual?",
                "Cerrar sesión",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (option == JOptionPane.YES_OPTION) {
            if (onLogout != null) {
                onLogout.run();
            } else if (onBack != null) {
                onBack.run();
            }
        }
    }

    private RoleModel getSelectedRole() {
        int row = rolesTable.getSelectedRow();
        if (row >= 0) {
            return tableModel.getRoleAt(row);
        }
        return null;
    }

    private void updateCountLabel() {
        countLabel.setText("Mostrando " + tableModel.getDisplayedRolesCount() + " de " + tableModel.getTotalRolesCount() + " roles");
    }

    @Override
    public void render() {
        setVisible(true);
    }

    @Override
    public void displayRoles(List<RoleModel> roles) {
        tableModel.setRoles(roles);
        updateCountLabel();
    }

    @Override
    public void setAvailablePermissions(List<PermissionModel> permissions) {
    }

    @Override
    public void setLoading(boolean loading) {
        setCursor(Cursor.getPredefinedCursor(loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (newRoleButton != null) {
            newRoleButton.setEnabled(!loading);
        }
        if (rolesTable != null) {
            rolesTable.setEnabled(!loading);
        }
    }

    @Override
    public void showSuccessMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Operación Exitosa", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void showErrorMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void showWarningMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    @Override
    public void promptDeleteConfirmation(RoleModel role, Runnable onConfirm) {
        DeleteConfirmDialog dialog = new DeleteConfirmDialog(this, role, onConfirm);
        dialog.setVisible(true);
    }

    @Override
    public void openCreateRoleDialog(List<PermissionModel> permissions) {
        closeRoleDialog();
        currentRoleDialog = new RoleDialog(this, null, permissions, saveNewHandler, null);
        currentRoleDialog.setVisible(true);
    }

    @Override
    public void openEditRoleDialog(RoleModel role, List<PermissionModel> permissions) {
        closeRoleDialog();
        currentRoleDialog = new RoleDialog(this, role, permissions, null, saveUpdateHandler);
        currentRoleDialog.setVisible(true);
    }

    @Override
    public void closeRoleDialog() {
        if (currentRoleDialog != null) {
            currentRoleDialog.dispose();
            currentRoleDialog = null;
        }
    }

    @Override
    public void onRefreshRequested(Runnable handler) {
        this.refreshHandler = handler;
    }

    @Override
    public void onCreateRequested(Runnable handler) {
        this.createHandler = handler;
    }

    @Override
    public void onEditRequested(Consumer<RoleModel> handler) {
        this.editHandler = handler;
    }

    @Override
    public void onDeleteRequested(Consumer<RoleModel> handler) {
        this.deleteHandler = handler;
    }

    @Override
    public void onFilterChanged(Consumer<RoleTableModel.StatusFilter> handler) {
        this.filterHandler = handler;
    }

    @Override
    public void onSaveNewRole(Consumer<RoleCreateRequest> handler) {
        this.saveNewHandler = handler;
    }

    @Override
    public void onSaveUpdatedRole(BiConsumer<Long, RoleUpdateRequest> handler) {
        this.saveUpdateHandler = handler;
    }
}
