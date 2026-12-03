package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientTableModel;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Vista Swing (Humble View, D-030) para la búsqueda y consulta de pacientes (CU-ADM-10).
 * Homogénea visualmente con la vista web (D-031).
 */
public class SwingPatientSearchView extends JFrame implements PatientSearchView {

    private static final Color CARD_BORDER = new Color(0xE2E8F0);
    private static final Color BADGE_BORDER = new Color(0xBAE6FD);
    private static final Color ROW_DIVIDER = new Color(0xF1F5F9);
    private static final Color INACTIVE_BG = new Color(0xFEF3C7);
    private static final Color INACTIVE_FG = new Color(0xB45309);
    private static final Color ACTIVE_BG = new Color(0xDCFCE7);
    private static final Color ACTIVE_FG = new Color(0x15803D);

    private enum StatusOption {
        ALL("Todos", null),
        ACTIVE("Solo activos", Boolean.TRUE),
        INACTIVE("Solo inactivos", Boolean.FALSE);

        private final String label;
        private final Boolean value;

        StatusOption(String label, Boolean value) {
            this.label = label;
            this.value = value;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final SessionToken session;
    private final Runnable onBack;
    private final Runnable onLogout;
    private final Runnable onNewPatient;

    private final PatientTableModel tableModel = new PatientTableModel();
    private JTextField dniField;
    private JTextField sipField;
    private JTextField nameField;
    private JTextField birthDateField;
    private JComboBox<StatusOption> activeCombo;

    private JButton searchButton;
    private JButton clearButton;
    private JButton newPatientButton;
    private JTable patientsTable;
    private JLabel countLabel;
    private JLabel statusLabel;

    private Consumer<PatientSearchCriteria> searchHandler;
    private Consumer<Long> viewDetailHandler;
    private Runnable clearHandler;

    public SwingPatientSearchView(
            SessionToken session,
            Runnable onBack,
            Runnable onLogout,
            Runnable onNewPatient) {
        super("Servicio de Radiodiagnóstico - Búsqueda y Consulta de Pacientes");
        this.session = Objects.requireNonNull(session, "session");
        this.onBack = onBack;
        this.onLogout = onLogout;
        this.onNewPatient = onNewPatient;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 660));
        buildUi();
        getContentPane().setPreferredSize(new Dimension(1280, 760));
        pack();
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        getRootPane().setDefaultButton(searchButton);
        root.registerKeyboardAction(e -> triggerSearch(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.CARD_BACKGROUND);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, CARD_BORDER),
                new EmptyBorder(12, 32, 12, 32)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        JPanel brandBadge = createIconBadge(UiTheme.HEADER_BG, BADGE_BORDER, 38, 10);
        brandBadge.add(new JLabel(new MaterialIcon(UiTheme.ICON_HOSPITAL, 22, UiTheme.PRIMARY)));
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

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel userName = new JLabel(session.name() != null && !session.name().isBlank()
                ? session.name() : "Usuario");
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(13.5f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel(session.userRole().name());
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);
        userText.add(roleLabel);
        right.add(userText);

        JButton logoutBtn = RoundedButton.lightBlue("Cerrar sesión",
                new MaterialIcon(UiTheme.ICON_LOGOUT, 16, UiTheme.PRIMARY));
        logoutBtn.setPreferredSize(new Dimension(145, 36));
        logoutBtn.addActionListener(e -> {
            if (onLogout != null) {
                onLogout.run();
            }
        });
        right.add(logoutBtn);

        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(16, 40, 20, 40));

        JPanel breadcrumbs = buildBreadcrumbs();

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);
        topStack.add(breadcrumbs);
        topStack.add(Box.createVerticalStrut(12));
        topStack.add(buildFilterCard());

        body.add(topStack, BorderLayout.NORTH);
        body.add(buildResultsCard(), BorderLayout.CENTER);
        return body;
    }

    private JPanel buildBreadcrumbs() {
        JPanel breadcrumbs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        breadcrumbs.setOpaque(false);
        breadcrumbs.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton backBtn = new JButton("Panel Principal",
                new MaterialIcon(UiTheme.ICON_HOME, 16, UiTheme.PRIMARY));
        backBtn.setUI(new BasicButtonUI());
        backBtn.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        backBtn.setForeground(UiTheme.PRIMARY);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setFocusPainted(false);
        backBtn.setOpaque(false);
        backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backBtn.setMargin(new Insets(0, 0, 0, 0));
        backBtn.setIconTextGap(5);
        backBtn.addActionListener(e -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        JLabel sep = new JLabel("›");
        sep.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        sep.setForeground(new Color(0x94A3B8));

        JLabel current = new JLabel("Maestro de pacientes");
        current.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        current.setForeground(UiTheme.TEXT);

        breadcrumbs.add(backBtn);
        breadcrumbs.add(sep);
        breadcrumbs.add(current);
        return breadcrumbs;
    }

    private JPanel buildFilterCard() {
        JPanel card = createRoundedCard();
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(20, 24, 20, 24));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel cardHeader = new JPanel(new BorderLayout(14, 0));
        cardHeader.setOpaque(false);
        JPanel iconBadge = createIconBadge(UiTheme.HEADER_BG, BADGE_BORDER, 42, 12);
        iconBadge.add(new JLabel(new MaterialIcon("person_search", 24, UiTheme.PRIMARY)));
        cardHeader.add(iconBadge, BorderLayout.WEST);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Búsqueda y Consulta de Pacientes");
        title.setFont(UiTheme.FONT_TITLE.deriveFont(19f));
        title.setForeground(UiTheme.TEXT);
        JLabel subtitle = new JLabel(
                "Localice pacientes en el censo mediante filtros multicriterio, consulte su ficha o dé de alta un nuevo paciente.");
        subtitle.setFont(UiTheme.FONT_SMALL.deriveFont(13f));
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(subtitle);
        cardHeader.add(titleStack, BorderLayout.CENTER);

        card.add(cardHeader, BorderLayout.NORTH);

        JPanel fieldsGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        fieldsGrid.setOpaque(false);

        dniField = new PlaceholderTextField("Ej. 12345678Z");
        sipField = new PlaceholderTextField("Ej. 12345678");
        nameField = new PlaceholderTextField("Ej. Pérez García");
        birthDateField = new PlaceholderTextField("AAAA-MM-DD");
        birthDateField.setToolTipText("Formato AAAA-MM-DD");
        activeCombo = createStyledStatusCombo();

        fieldsGrid.add(labeledField("DNI / NIE", dniField));
        fieldsGrid.add(labeledField("Código SIP", sipField));
        fieldsGrid.add(labeledField("Nombre o apellidos", nameField));
        fieldsGrid.add(labeledField("Fecha de nacimiento", birthDateField));
        fieldsGrid.add(labeledField("Estado", activeCombo));

        JPanel buttonsBar = new JPanel(new BorderLayout());
        buttonsBar.setOpaque(false);

        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftBtns.setOpaque(false);
        searchButton = RoundedButton.primary("Buscar",
                new MaterialIcon("search", 16, Color.WHITE));
        searchButton.setPreferredSize(new Dimension(112, 38));
        searchButton.addActionListener(e -> triggerSearch());

        clearButton = RoundedButton.lightBlue("Limpiar filtros",
                new MaterialIcon("filter_alt_off", 16, UiTheme.PRIMARY));
        clearButton.setPreferredSize(new Dimension(150, 38));
        clearButton.addActionListener(e -> {
            if (clearHandler != null) {
                clearHandler.run();
            }
        });

        leftBtns.add(searchButton);
        leftBtns.add(Box.createHorizontalStrut(10));
        leftBtns.add(clearButton);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightBtns.setOpaque(false);
        newPatientButton = new RoundedButton(
                "Nuevo paciente",
                UiTheme.SUCCESS_BG,
                new Color(0xD1FAE5),
                UiTheme.SUCCESS_BORDER,
                UiTheme.BORDER,
                UiTheme.SUCCESS_TEXT,
                UiTheme.SUCCESS_BORDER,
                10);
        newPatientButton.setIcon(new MaterialIcon(UiTheme.ICON_PERSON_ADD, 16, UiTheme.SUCCESS_TEXT));
        newPatientButton.setIconTextGap(6);
        newPatientButton.setPreferredSize(new Dimension(160, 38));
        newPatientButton.setVisible(onNewPatient != null);
        newPatientButton.addActionListener(e -> {
            if (onNewPatient != null) {
                onNewPatient.run();
            }
        });
        rightBtns.add(newPatientButton);

        buttonsBar.add(leftBtns, BorderLayout.WEST);
        buttonsBar.add(rightBtns, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, CARD_BORDER),
                new EmptyBorder(16, 0, 0, 0)));
        center.add(fieldsGrid, BorderLayout.CENTER);
        center.add(buttonsBar, BorderLayout.SOUTH);

        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private JPanel labeledField(String labelText, JComponent input) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_LABEL.deriveFont(12.5f));
        label.setForeground(UiTheme.TEXT);
        input.setPreferredSize(new Dimension(150, 38));
        panel.add(label, BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private JComboBox<StatusOption> createStyledStatusCombo() {
        JComboBox<StatusOption> combo = new JComboBox<>(StatusOption.values());
        combo.setSelectedItem(StatusOption.ACTIVE);
        combo.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        combo.setBackground(Color.WHITE);
        combo.setForeground(UiTheme.TEXT);
        combo.setOpaque(false);
        combo.setFocusable(false);
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        try {
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(UiTheme.TEXT_MUTED);
                            int cx = getWidth() / 2 - 2;
                            int cy = getHeight() / 2 - 1;
                            int[] xs = {cx - 4, cx, cx + 4};
                            int[] ys = {cy - 2, cy + 3, cy - 2};
                            g2.fillPolygon(xs, ys, 3);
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
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Sin fondo extra para evitar cajas internas
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 10, 10);
                    g2.setColor(UiTheme.BORDER);
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                } finally {
                    g2.dispose();
                }
                if (!comboBox.isEditable()) {
                    paintCurrentValue(g, rectangleForCurrentValue(), false);
                }
            }
        });
        combo.setBorder(new EmptyBorder(4, 10, 4, 6));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
                if (index < 0) {
                    lbl.setOpaque(false);
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
                    lbl.setForeground(UiTheme.TEXT);
                } else {
                    lbl.setOpaque(true);
                    lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                    lbl.setBackground(isSelected ? UiTheme.HEADER_BG : Color.WHITE);
                    lbl.setForeground(isSelected ? UiTheme.PRIMARY : UiTheme.TEXT);
                }
                return lbl;
            }
        });
        return combo;
    }

    private JPanel buildResultsCard() {
        JPanel card = createRoundedCard();
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Resultados de búsqueda");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT);
        countLabel = new JLabel("0 pacientes");
        countLabel.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        countLabel.setForeground(UiTheme.TEXT_MUTED);
        top.add(title, BorderLayout.WEST);
        top.add(countLabel, BorderLayout.EAST);

        patientsTable = new JTable(tableModel);
        patientsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        patientsTable.setRowHeight(54);
        patientsTable.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        patientsTable.setForeground(UiTheme.TEXT);
        patientsTable.setBackground(Color.WHITE);
        patientsTable.setSelectionBackground(new Color(0xF8FAFC));
        patientsTable.setSelectionForeground(UiTheme.TEXT);
        patientsTable.setGridColor(ROW_DIVIDER);
        patientsTable.setShowVerticalLines(false);
        patientsTable.setShowHorizontalLines(true);
        patientsTable.setIntercellSpacing(new Dimension(0, 1));
        patientsTable.setFillsViewportHeight(true);
        patientsTable.setAutoCreateRowSorter(true);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(Color.WHITE);
                label.setForeground(UiTheme.TEXT_MUTED);
                label.setFont(UiTheme.FONT_LABEL.deriveFont(11.5f));
                label.setHorizontalAlignment(column >= 6 ? SwingConstants.CENTER : SwingConstants.LEFT);
                label.setBorder(new CompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
                        new EmptyBorder(0, column >= 6 ? 0 : 12, 0, 0)));
                return label;
            }
        };
        patientsTable.getTableHeader().setDefaultRenderer(headerRenderer);
        patientsTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        patientsTable.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer textCellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(isSelected ? new Color(0xF8FAFC) : Color.WHITE);
                label.setForeground(UiTheme.TEXT);
                label.setBorder(new EmptyBorder(0, 12, 0, 8));
                return label;
            }
        };
        for (int col = 0; col <= 5; col++) {
            patientsTable.getColumnModel().getColumn(col).setCellRenderer(textCellRenderer);
        }
        patientsTable.getColumnModel().getColumn(6).setCellRenderer(new PatientStatusRenderer());
        patientsTable.getColumnModel().getColumn(7).setCellRenderer(new ViewActionRenderer());
        patientsTable.getColumnModel().getColumn(7).setCellEditor(new ViewActionEditor());

        int[] widths = {115, 105, 220, 110, 90, 130, 100, 115};
        for (int i = 0; i < widths.length; i++) {
            patientsTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        patientsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && patientsTable.getSelectedRow() >= 0) {
                    int col = patientsTable.columnAtPoint(e.getPoint());
                    if (col != 7) {
                        triggerDetailForViewRow(patientsTable.getSelectedRow());
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(patientsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UiTheme.BACKGROUND);
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, CARD_BORDER),
                new EmptyBorder(10, 32, 10, 32)));

        JLabel copyright = new JLabel(
                "Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica · SESCAM",
                SwingConstants.CENTER);
        copyright.setFont(UiTheme.FONT_SMALL);
        copyright.setForeground(UiTheme.TEXT_MUTED);
        footer.add(copyright, BorderLayout.CENTER);

        statusLabel = new JLabel("");
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.TEXT_MUTED);
        footer.add(statusLabel, BorderLayout.EAST);
        return footer;
    }

    private void triggerSearch() {
        if (searchHandler == null) {
            return;
        }
        StatusOption opt = (StatusOption) activeCombo.getSelectedItem();
        PatientSearchCriteria criteria = new PatientSearchCriteria(
                dniField.getText(),
                sipField.getText(),
                nameField.getText(),
                birthDateField.getText(),
                opt != null ? opt.value : null);
        searchHandler.accept(criteria);
    }

    private void triggerDetailForViewRow(int viewRow) {
        if (viewDetailHandler == null || viewRow < 0) {
            return;
        }
        int modelRow = patientsTable.convertRowIndexToModel(viewRow);
        PatientSummaryModel patient = tableModel.getPatientAt(modelRow);
        viewDetailHandler.accept(patient != null ? patient.id() : null);
    }

    @Override
    public void setPatients(List<PatientSummaryModel> patients) {
        if (patientsTable.isEditing()) {
            patientsTable.getCellEditor().cancelCellEditing();
        }
        tableModel.setPatients(patients);
        int count = tableModel.getRowCount();
        countLabel.setText(count == 1 ? "1 paciente" : count + " pacientes");
        statusLabel.setText("");
    }

    @Override
    public void showPatientDetails(PatientDetailModel patient) {
        if (patient != null && isDisplayable()) {
            PatientDetailDialog dialog = new PatientDetailDialog(this, patient);
            dialog.setVisible(true);
        }
    }

    @Override
    public void setLoading(boolean loading) {
        searchButton.setEnabled(!loading);
        clearButton.setEnabled(!loading);
        setCursor(loading ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
        statusLabel.setText(loading ? "Consultando censo..." : "");
    }

    @Override
    public void clearFilters() {
        dniField.setText("");
        sipField.setText("");
        nameField.setText("");
        birthDateField.setText("");
        activeCombo.setSelectedItem(StatusOption.ALL);
        tableModel.clear();
        countLabel.setText("0 pacientes");
        statusLabel.setText("");
    }

    @Override
    public void showInfoMessage(String message) {
        statusLabel.setText("");
        JOptionPane.showMessageDialog(this, message, "Información", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void showWarningMessage(String message) {
        statusLabel.setText("");
        JOptionPane.showMessageDialog(this, message, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    @Override
    public void showErrorMessage(String message) {
        statusLabel.setText("");
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void navigateToLogin() {
        if (onLogout != null) {
            onLogout.run();
        }
    }

    @Override
    public boolean isViewActive() {
        return isDisplayable();
    }

    @Override
    public void bindEvents(
            Consumer<PatientSearchCriteria> onSearch,
            Consumer<Long> onViewDetail,
            Runnable onClearFilters) {
        this.searchHandler = onSearch;
        this.viewDetailHandler = onViewDetail;
        this.clearHandler = onClearFilters;
    }

    public void setDniFilterAndSearch(String dni) {
        dniField.setText(dni != null ? dni : "");
        activeCombo.setSelectedItem(StatusOption.ALL);
        triggerSearch();
    }

    // ------------------------------------------------------------------
    // Auxiliares visuales (tarjetas, placeholders y renderers de tabla)
    // ------------------------------------------------------------------

    private static JPanel createRoundedCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(CARD_BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                } finally {
                    g2.dispose();
                }
            }
        };
        card.setOpaque(false);
        return card;
    }

    private static JPanel createIconBadge(Color bg, Color border, int size, int arc) {
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, (size - 24) / 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                    g2.setColor(border);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                } finally {
                    g2.dispose();
                }
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(size, size));
        return badge;
    }

    private static final class PlaceholderTextField extends JTextField {
        private final String placeholder;
        private boolean focused;

        PlaceholderTextField(String placeholder) {
            this.placeholder = placeholder;
            setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
            setForeground(UiTheme.TEXT);
            setOpaque(false);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);

            if (getText().isEmpty() && !focused && placeholder != null) {
                Graphics2D g2p = (Graphics2D) g.create();
                try {
                    g2p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2p.setColor(new Color(0x94A3B8));
                    g2p.setFont(getFont());
                    int baseline = (getHeight() + g2p.getFontMetrics().getAscent() - g2p.getFontMetrics().getDescent()) / 2;
                    g2p.drawString(placeholder, 12, baseline);
                } finally {
                    g2p.dispose();
                }
            }

            Graphics2D g2b = (Graphics2D) g.create();
            try {
                g2b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2b.setColor(focused ? UiTheme.PRIMARY : UiTheme.BORDER);
                g2b.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            } finally {
                g2b.dispose();
            }
        }
    }

    private static final class PatientStatusRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 11));

        PatientStatusRenderer() {
            panel.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            panel.removeAll();
            panel.setBackground(isSelected ? new Color(0xF8FAFC) : Color.WHITE);
            boolean active = Boolean.TRUE.equals(value);
            panel.add(new RoleTableRenderers.PillBadge(
                    active ? "Activo" : "Inactivo",
                    active ? ACTIVE_BG : INACTIVE_BG,
                    active ? ACTIVE_FG : INACTIVE_FG));
            return panel;
        }
    }

    private static final class ViewActionRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 9));
        private final JButton button = RoundedButton.lightBlue("Ver Ficha", null);

        ViewActionRenderer() {
            panel.setOpaque(true);
            button.setPreferredSize(new Dimension(92, 34));
            panel.add(button);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            panel.setBackground(isSelected ? new Color(0xF8FAFC) : Color.WHITE);
            return panel;
        }
    }

    private final class ViewActionEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 9));
        private final JButton button = RoundedButton.lightBlue("Ver Ficha", null);
        private int editingRow = -1;

        ViewActionEditor() {
            panel.setOpaque(true);
            panel.setBackground(new Color(0xF8FAFC));
            button.setPreferredSize(new Dimension(92, 34));
            button.addActionListener(e -> {
                int targetRow = editingRow;
                fireEditingStopped();
                triggerDetailForViewRow(targetRow);
            });
            panel.add(button);
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            this.editingRow = row;
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "Ver Ficha";
        }
    }
}
