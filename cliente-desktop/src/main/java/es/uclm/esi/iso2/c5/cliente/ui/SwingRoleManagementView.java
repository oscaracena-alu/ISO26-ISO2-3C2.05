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
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Vista gráfica Swing para la gestión de roles y permisos (RBAC).
 *
 * Réplica fiel del diseño web con tarjeta superior de acciones, filtro de estado,
 * tabla con píldoras de colores y diálogos modales.
 */
public class SwingRoleManagementView extends JFrame implements RoleManagementView {

    private final SessionToken session;
    private final Runnable onBack;

    private final RoleTableModel tableModel = new RoleTableModel();
    private JTable rolesTable;
    private JLabel countLabel;
    private JComboBox<RoleTableModel.StatusFilter> filterCombo;
    private JButton newRoleButton;
    private JButton refreshButton;
    private JButton assignRoleButton;

    private RoleDialog currentRoleDialog;

    // Handlers
    private Runnable refreshHandler;
    private Runnable createHandler;
    private Consumer<RoleModel> editHandler;
    private Consumer<RoleModel> deleteHandler;
    private Consumer<RoleModel> assignRoleHandler;
    private Consumer<RoleTableModel.StatusFilter> filterHandler;
    private Consumer<RoleCreateRequest> saveNewHandler;
    private BiConsumer<Long, RoleUpdateRequest> saveUpdateHandler;
    private BiConsumer<Long, Long> assignRoleSubmitHandler;

    public SwingRoleManagementView(SessionToken session, Runnable onBack) {
        super("Servicio de Radiodiagnóstico - Gestión de Roles y Permisos (RBAC)");
        this.session = Objects.requireNonNull(session, "session");
        this.onBack = onBack;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1100, 750);
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(14, 28, 14, 28)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(new HospitalIcon(38)));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hospital General");
        title.setFont(UiTheme.FONT_BOLD.deriveFont(17f));
        title.setForeground(UiTheme.TEXT);
        JLabel subtitle = new JLabel("Servicio de Radiodiagnóstico");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        brandText.add(title);
        brandText.add(subtitle);
        brand.add(brandText);
        header.add(brand, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel userName = new JLabel(session.name() != null ? session.name() : "Administrador General");
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(14f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel("Administrador · " + session.role());
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);
        userText.add(roleLabel);
        right.add(userText);

        JButton backBtn = RoundedButton.secondary("Volver al Panel");
        backBtn.setPreferredSize(new Dimension(140, 36));
        backBtn.addActionListener(e -> {
            dispose();
            if (onBack != null) {
                onBack.run();
            }
        });
        right.add(backBtn);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(20, 28, 20, 28));

        // 1. Breadcrumbs
        JPanel breadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        breadcrumb.setOpaque(false);
        breadcrumb.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel bcHome = new JLabel("🏠 Panel Principal");
        bcHome.setFont(UiTheme.FONT_SMALL);
        bcHome.setForeground(UiTheme.PRIMARY);
        JLabel bcSep = new JLabel("›");
        bcSep.setFont(UiTheme.FONT_SMALL);
        bcSep.setForeground(UiTheme.TEXT_MUTED);
        JLabel bcCurrent = new JLabel("Roles y permisos");
        bcCurrent.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        bcCurrent.setForeground(UiTheme.TEXT);
        breadcrumb.add(bcHome);
        breadcrumb.add(bcSep);
        breadcrumb.add(bcCurrent);
        body.add(breadcrumb);
        body.add(Box.createVerticalStrut(14));

        // 2. Tarjeta principal RBAC
        JPanel cardHeader = new JPanel(new BorderLayout(16, 12));
        cardHeader.setBackground(Color.WHITE);
        cardHeader.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(20, 24, 18, 24)));
        cardHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        JPanel titlePanel = new JPanel(new BorderLayout(12, 0));
        titlePanel.setOpaque(false);

        JLabel shieldIcon = new JLabel("🛡");
        shieldIcon.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 28));
        shieldIcon.setForeground(UiTheme.PRIMARY);
        titlePanel.add(shieldIcon, BorderLayout.WEST);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        JLabel rbacTitle = new JLabel("Gestión de Roles y Permisos (RBAC)");
        rbacTitle.setFont(UiTheme.FONT_TITLE.deriveFont(20f));
        rbacTitle.setForeground(UiTheme.TEXT);
        JLabel rbacSubtitle = new JLabel("Administre los perfiles de acceso y asigne privilegios por módulo funcional.");
        rbacSubtitle.setFont(UiTheme.FONT_SUBTITLE);
        rbacSubtitle.setForeground(UiTheme.TEXT_MUTED);
        textPanel.add(rbacTitle);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(rbacSubtitle);
        titlePanel.add(textPanel, BorderLayout.CENTER);
        cardHeader.add(titlePanel, BorderLayout.WEST);

        // Botones superiores a la derecha
        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topActions.setOpaque(false);

        refreshButton = RoundedButton.secondary("Refrescar");
        refreshButton.setPreferredSize(new Dimension(110, 38));
        refreshButton.addActionListener(e -> {
            if (refreshHandler != null) {
                refreshHandler.run();
            }
        });
        topActions.add(refreshButton);

        assignRoleButton = RoundedButton.secondary("Asignar a Usuario");
        assignRoleButton.setPreferredSize(new Dimension(150, 38));
        assignRoleButton.addActionListener(e -> {
            RoleModel selected = getSelectedRole();
            if (assignRoleHandler != null) {
                assignRoleHandler.accept(selected);
            }
        });
        topActions.add(assignRoleButton);

        newRoleButton = RoundedButton.primary("⊕  Nuevo Rol");
        newRoleButton.setPreferredSize(new Dimension(140, 38));
        newRoleButton.addActionListener(e -> {
            if (createHandler != null) {
                createHandler.run();
            }
        });
        topActions.add(newRoleButton);
        cardHeader.add(topActions, BorderLayout.EAST);

        // Barra de filtro por estado
        JPanel filterBar = new JPanel(new BorderLayout());
        filterBar.setOpaque(false);
        filterBar.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterLeft.setOpaque(false);
        JLabel filterLabel = new JLabel("Estado:");
        filterLabel.setFont(UiTheme.FONT_LABEL);
        filterLabel.setForeground(UiTheme.TEXT);
        filterLeft.add(filterLabel);

        filterCombo = new JComboBox<>(RoleTableModel.StatusFilter.values());
        filterCombo.setFont(UiTheme.FONT_BASE);
        filterCombo.setPreferredSize(new Dimension(160, 32));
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

        // 3. Tabla de Roles
        rolesTable = new JTable(tableModel);
        rolesTable.setRowHeight(44);
        rolesTable.setFont(UiTheme.FONT_BASE);
        rolesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rolesTable.setGridColor(new Color(0xF1F5F9));
        rolesTable.setShowVerticalLines(false);
        rolesTable.setIntercellSpacing(new Dimension(0, 1));
        rolesTable.getTableHeader().setFont(UiTheme.FONT_LABEL.deriveFont(12f));
        rolesTable.getTableHeader().setForeground(new Color(0x475569));
        rolesTable.getTableHeader().setBackground(new Color(0xF8FAFC));
        rolesTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        rolesTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));

        // Configuración de anchos y renderers
        rolesTable.getColumnModel().getColumn(0).setPreferredWidth(170); // Nombre
        rolesTable.getColumnModel().getColumn(1).setPreferredWidth(320); // Descripción
        rolesTable.getColumnModel().getColumn(2).setPreferredWidth(100); // Estado
        rolesTable.getColumnModel().getColumn(3).setPreferredWidth(120); // Tipo
        rolesTable.getColumnModel().getColumn(4).setPreferredWidth(120); // Permisos
        rolesTable.getColumnModel().getColumn(5).setPreferredWidth(100); // Acciones

        // Renderer de nombre en negrita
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

        JScrollPane tableScroll = new JScrollPane(rolesTable);
        tableScroll.setBorder(new LineBorder(UiTheme.BORDER, 1, true));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(tableScroll);

        return body;
    }

    private JPanel buildFooter() {
        JLabel footer = new JLabel("Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica · SESCAM");
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_MUTED);
        footer.setBorder(new EmptyBorder(8, 16, 12, 16));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BACKGROUND);
        panel.add(footer, BorderLayout.CENTER);
        return panel;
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

    // RoleManagementView implementation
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
        // Almacenado si fuera necesario
    }

    @Override
    public void setLoading(boolean loading) {
        setCursor(Cursor.getPredefinedCursor(loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        newRoleButton.setEnabled(!loading);
        refreshButton.setEnabled(!loading);
        assignRoleButton.setEnabled(!loading);
        rolesTable.setEnabled(!loading);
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
    public void openAssignRoleDialog(RoleModel role) {
        AssignRoleDialog dialog = new AssignRoleDialog(this, role, assignRoleSubmitHandler);
        dialog.setVisible(true);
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
    public void onAssignRoleRequested(Consumer<RoleModel> handler) {
        this.assignRoleHandler = handler;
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

    @Override
    public void onAssignRoleSubmit(BiConsumer<Long, Long> handler) {
        this.assignRoleSubmitHandler = handler;
    }
}
