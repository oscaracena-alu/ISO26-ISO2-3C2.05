package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureTableModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog.ModalityType;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Diálogo modal del catálogo de tipos de prueba (CU-SYS-02).
 *
 * <p>Contiene el listado con filtros, el formulario de alta y edición y el
 * banner de mensajes. Implementa {@link ProcedureCatalogView} para que el
 * controlador pueda probarse sin abrir la interfaz.</p>
 */
public class ProcedureCatalogDialog extends JDialog implements ProcedureCatalogView {

    private static final String CARD_LIST = "list";
    private static final String CARD_FORM = "form";

    private final SessionToken session;
    private final ProcedureTableModel tableModel = new ProcedureTableModel();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);

    private JTable proceduresTable;
    private JTextField searchField;
    private JComboBox<String> modalityFilter;
    private JComboBox<String> stateFilter;
    private JButton searchButton;
    private JButton clearButton;
    private JButton refreshButton;
    private JButton createButton;
    private JLabel countLabel;
    private JLabel emptyLabel;
    private JPanel bannerPanel;
    private JLabel bannerLabel;

    private JLabel formTitleLabel;
    private JTextField nameField;
    private JComboBox<String> modalityField;
    private JSpinner durationSpinner;
    private JTextArea preparationArea;
    private JCheckBox contrastCheck;
    private JCheckBox consentCheck;
    private JLabel formErrorLabel;
    private JButton saveButton;
    private ProcedureModel editingProcedure;

    private boolean readOnly;
    private boolean loading;
    private boolean formVisible;
    private boolean updatingModalities;

    private Runnable refreshHandler;
    private Runnable createHandler;
    private Consumer<ProcedureModel> editHandler;
    private Consumer<ProcedureModel> deactivateHandler;
    private Consumer<ProcedureFilter> filterHandler;
    private Consumer<ProcedureCreateRequest> saveNewHandler;
    private BiConsumer<Long, ProcedureUpdateRequest> saveUpdateHandler;

    public ProcedureCatalogDialog(Window owner, SessionToken session) {
        super(owner, "Catálogo de tipos de prueba", ModalityType.APPLICATION_MODAL);
        this.session = Objects.requireNonNull(session, "session");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 640));
        setContentPane(buildContent());
        setSize(1180, 740);
        setLocationRelativeTo(owner);
    }

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        cards.setBackground(UiTheme.BACKGROUND);
        cards.add(buildListPanel(), CARD_LIST);
        cards.add(buildFormPanel(), CARD_FORM);
        cardLayout.show(cards, CARD_LIST);
        root.add(cards, BorderLayout.CENTER);

        root.add(buildFooter(), BorderLayout.SOUTH);
        return root;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                new EmptyBorder(16, 24, 16, 24)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(new MaterialIcon("science", 28, UiTheme.PRIMARY)));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Catálogo de tipos de prueba");
        title.setFont(UiTheme.FONT_TITLE.deriveFont(20f));
        title.setForeground(UiTheme.TEXT);
        titles.add(title);

        JLabel subtitle = new JLabel(
                "CU-SYS-02 · Consulte y gestione las pruebas diagnósticas del servicio");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        titles.add(subtitle);

        brand.add(titles);
        header.add(brand, BorderLayout.WEST);

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        userPanel.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        userText.setOpaque(false);

        JLabel userName = new JLabel(
                session.name() == null || session.name().isBlank() ? "Usuario" : session.name());
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(13f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);

        JLabel roleLabel = new JLabel(
                session.userRole().displayName() + " · " + session.role());
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(roleLabel);

        userPanel.add(userText);

        JButton closeButton = RoundedButton.secondary("Cerrar");
        closeButton.setPreferredSize(new Dimension(100, 34));
        closeButton.addActionListener(event -> dispose());
        userPanel.add(closeButton);

        header.add(userPanel, BorderLayout.EAST);
        return header;
    }

    private JComponent buildListPanel() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(16, 24, 16, 24));

        bannerPanel = new JPanel(new BorderLayout());
        bannerPanel.setOpaque(true);
        bannerPanel.setVisible(false);
        bannerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        bannerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        bannerLabel = new JLabel();
        bannerLabel.setFont(UiTheme.FONT_BOLD.deriveFont(13f));
        bannerLabel.setBorder(new EmptyBorder(10, 14, 10, 14));
        bannerPanel.add(bannerLabel, BorderLayout.CENTER);

        body.add(bannerPanel);
        body.add(Box.createVerticalStrut(12));
        body.add(buildFilterBar());
        body.add(Box.createVerticalStrut(14));
        body.add(buildTableCard());
        return body;
    }

    private JComponent buildFilterBar() {
        JPanel card = new JPanel(new BorderLayout(12, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(0xE2E8F0), 1, true),
                new EmptyBorder(12, 14, 12, 14)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        fields.setOpaque(false);

        searchField = createTextField();
        searchField.setPreferredSize(new Dimension(210, 34));
        searchField.setToolTipText("Buscar por denominación");
        searchField.addActionListener(event -> emitFilter());
        fields.add(labeledInline("Denominación", searchField));

        modalityFilter = new JComboBox<>(new String[]{"Todas"});
        modalityFilter.setPreferredSize(new Dimension(175, 34));
        modalityFilter.setFont(UiTheme.FONT_BASE);
        modalityFilter.addActionListener(event -> emitFilter());
        fields.add(labeledInline("Modalidad", modalityFilter));

        stateFilter = new JComboBox<>(new String[]{"Todos", "Activos", "Inactivos"});
        stateFilter.setPreferredSize(new Dimension(125, 34));
        stateFilter.setFont(UiTheme.FONT_BASE);
        stateFilter.addActionListener(event -> emitFilter());
        fields.add(labeledInline("Estado", stateFilter));

        searchButton = RoundedButton.primary("Buscar");
        searchButton.setPreferredSize(new Dimension(96, 34));
        searchButton.addActionListener(event -> emitFilter());
        fields.add(searchButton);

        clearButton = RoundedButton.secondary("Limpiar");
        clearButton.setPreferredSize(new Dimension(88, 34));
        clearButton.addActionListener(event -> clearFilters());
        fields.add(clearButton);

        card.add(fields, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        refreshButton = RoundedButton.secondary("Actualizar",
                new MaterialIcon(UiTheme.ICON_REFRESH, 16, UiTheme.TEXT));
        refreshButton.setPreferredSize(new Dimension(130, 34));
        refreshButton.addActionListener(event -> {
            if (refreshHandler != null) {
                refreshHandler.run();
            }
        });
        actions.add(refreshButton);

        createButton = RoundedButton.primary("Nuevo tipo de prueba",
                new MaterialIcon(UiTheme.ICON_ADD, 16, Color.WHITE));
        createButton.setPreferredSize(new Dimension(190, 34));
        createButton.addActionListener(event -> {
            if (createHandler != null) {
                createHandler.run();
            }
        });
        actions.add(createButton);

        card.add(actions, BorderLayout.EAST);
        return card;
    }

    private JComponent buildTableCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(0xE2E8F0), 1, true),
                new EmptyBorder(10, 12, 12, 12)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        countLabel = new JLabel("Mostrando 0 de 0 tipos de prueba");
        countLabel.setFont(UiTheme.FONT_SMALL);
        countLabel.setForeground(UiTheme.TEXT_MUTED);
        card.add(countLabel, BorderLayout.NORTH);

        proceduresTable = new JTable(tableModel);
        proceduresTable.setRowHeight(44);
        proceduresTable.setFont(UiTheme.FONT_BASE);
        proceduresTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        proceduresTable.setSelectionBackground(new Color(0xF8FAFC));
        proceduresTable.setSelectionForeground(UiTheme.TEXT);
        proceduresTable.setGridColor(new Color(0xF1F5F9));
        proceduresTable.setShowVerticalLines(false);
        proceduresTable.setShowHorizontalLines(true);
        proceduresTable.setIntercellSpacing(new Dimension(0, 1));
        proceduresTable.setFillsViewportHeight(true);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(new Color(0xF8FAFC));
                label.setForeground(new Color(0x475569));
                label.setFont(UiTheme.FONT_LABEL.deriveFont(11.5f));
                label.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                label.setBorder(new CompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                        new EmptyBorder(0, column == 0 ? 12 : 0, 0, 0)));
                return label;
            }
        };
        proceduresTable.getTableHeader().setDefaultRenderer(headerRenderer);
        proceduresTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        proceduresTable.getTableHeader().setReorderingAllowed(false);

        int[] widths = {220, 170, 95, 95, 125, 100, 105};
        for (int i = 0; i < widths.length; i++) {
            proceduresTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        DefaultTableCellRenderer boldRenderer = new DefaultTableCellRenderer();
        boldRenderer.setFont(UiTheme.FONT_BOLD);
        boldRenderer.setBorder(new EmptyBorder(0, 12, 0, 0));
        proceduresTable.getColumnModel().getColumn(0).setCellRenderer(boldRenderer);

        DefaultTableCellRenderer centeredRenderer = new DefaultTableCellRenderer();
        centeredRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 1; i <= 4; i++) {
            proceduresTable.getColumnModel().getColumn(i).setCellRenderer(centeredRenderer);
        }

        proceduresTable.getColumnModel().getColumn(5)
                .setCellRenderer(new RoleTableRenderers.StatusCellRenderer());
        proceduresTable.getColumnModel().getColumn(6)
                .setCellRenderer(new ActionsCellRenderer());
        proceduresTable.getColumnModel().getColumn(6)
                .setCellEditor(new ActionsCellEditor());

        proceduresTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && !readOnly) {
                    ProcedureModel selected = getSelectedProcedure();
                    if (selected != null && editHandler != null) {
                        editHandler.accept(selected);
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(proceduresTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        emptyLabel = new JLabel("No hay tipos de prueba que coincidan con los filtros.",
                SwingConstants.CENTER);
        emptyLabel.setFont(UiTheme.FONT_BASE);
        emptyLabel.setForeground(UiTheme.TEXT_MUTED);
        emptyLabel.setBorder(new EmptyBorder(8, 0, 2, 0));
        emptyLabel.setVisible(false);
        card.add(emptyLabel, BorderLayout.SOUTH);

        return card;
    }

    private JComponent buildFormPanel() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(20, 28, 20, 28));

        formTitleLabel = new JLabel("Nuevo tipo de prueba");
        formTitleLabel.setFont(UiTheme.FONT_TITLE.deriveFont(20f));
        formTitleLabel.setForeground(UiTheme.TEXT);
        formTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(formTitleLabel);
        body.add(Box.createVerticalStrut(6));

        JLabel subtitle = new JLabel("Los campos marcados con * son obligatorios.");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(subtitle);
        body.add(Box.createVerticalStrut(16));

        nameField = createTextField();
        body.add(fieldBlock("Denominación *", nameField, "Entre 2 y 100 caracteres."));
        body.add(Box.createVerticalStrut(12));

        modalityField = new JComboBox<>();
        modalityField.setEditable(true);
        modalityField.setFont(UiTheme.FONT_BASE);
        modalityField.setPreferredSize(new Dimension(420, 34));
        modalityField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        modalityField.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(fieldBlock("Modalidad *", modalityField,
                "Escriba una modalidad o seleccione una de las existentes."));
        body.add(Box.createVerticalStrut(12));

        durationSpinner = new JSpinner(new SpinnerNumberModel(15, 1, 240, 1));
        durationSpinner.setFont(UiTheme.FONT_BASE);
        durationSpinner.setPreferredSize(new Dimension(110, 34));
        durationSpinner.setMaximumSize(new Dimension(140, 34));

        JPanel durationPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        durationPanel.setOpaque(false);
        durationPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        durationPanel.add(durationSpinner);
        JLabel minutesLabel = new JLabel("minutos");
        minutesLabel.setFont(UiTheme.FONT_BASE);
        minutesLabel.setForeground(UiTheme.TEXT_MUTED);
        durationPanel.add(minutesLabel);

        body.add(fieldBlock("Duración estimada *", durationPanel,
                "Entre 1 y 240 minutos."));
        body.add(Box.createVerticalStrut(12));

        preparationArea = new JTextArea(3, 30);
        preparationArea.setFont(UiTheme.FONT_BASE);
        preparationArea.setLineWrap(true);
        preparationArea.setWrapStyleWord(true);
        preparationArea.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)));

        JScrollPane preparationScroll = new JScrollPane(preparationArea);
        preparationScroll.setBorder(null);
        preparationScroll.setPreferredSize(new Dimension(600, 90));
        preparationScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        preparationScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(fieldBlock("Preparación previa", preparationScroll,
                "Máximo 500 caracteres. Puede dejarse vacío."));
        body.add(Box.createVerticalStrut(12));

        JPanel checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        checks.setOpaque(false);
        checks.setAlignmentX(Component.LEFT_ALIGNMENT);

        contrastCheck = new JCheckBox("Requiere contraste");
        contrastCheck.setFont(UiTheme.FONT_BASE);
        contrastCheck.setForeground(UiTheme.TEXT);
        contrastCheck.setOpaque(false);
        checks.add(contrastCheck);

        consentCheck = new JCheckBox("Requiere consentimiento informado");
        consentCheck.setFont(UiTheme.FONT_BASE);
        consentCheck.setForeground(UiTheme.TEXT);
        consentCheck.setOpaque(false);
        checks.add(consentCheck);

        body.add(checks);
        body.add(Box.createVerticalStrut(12));

        formErrorLabel = new JLabel();
        formErrorLabel.setFont(UiTheme.FONT_BOLD.deriveFont(13f));
        formErrorLabel.setForeground(UiTheme.ERROR_TEXT);
        formErrorLabel.setVisible(false);
        formErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(formErrorLabel);
        body.add(Box.createVerticalStrut(8));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton cancelButton = RoundedButton.secondary("Cancelar");
        cancelButton.setPreferredSize(new Dimension(110, 38));
        cancelButton.addActionListener(event -> closeProcedureDialog());
        footer.add(cancelButton);

        saveButton = RoundedButton.primary("Guardar",
                new MaterialIcon("save", 16, Color.WHITE));
        saveButton.setPreferredSize(new Dimension(140, 38));
        saveButton.addActionListener(event -> submitForm());
        footer.add(saveButton);

        body.add(footer);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JComponent buildFooter() {
        JLabel footer = new JLabel(
                "Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica · SESCAM");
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

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(UiTheme.FONT_BASE);
        field.setPreferredSize(new Dimension(420, 34));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        return field;
    }

    private JComponent labeledInline(String text, JComponent field) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panel.setOpaque(false);

        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_LABEL.deriveFont(12f));
        label.setForeground(UiTheme.TEXT_MUTED);
        panel.add(label);
        panel.add(field);
        return panel;
    }

    private JComponent fieldBlock(String labelText, JComponent field, String helpText) {
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setOpaque(false);
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(0, 0, 4, 0));
        block.add(label);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.add(field);
        block.add(Box.createVerticalStrut(3));

        JLabel help = new JLabel(helpText);
        help.setFont(UiTheme.FONT_SMALL);
        help.setForeground(UiTheme.TEXT_MUTED);
        help.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.add(help);

        return block;
    }

    private void emitFilter() {
        if (updatingModalities) {
            return;
        }

        ProcedureFilter filter = new ProcedureFilter(
                searchField != null ? searchField.getText() : "",
                selectedModality(),
                selectedActiveState());

        tableModel.setFilter(filter);
        if (filterHandler != null) {
            filterHandler.accept(filter);
        }
    }

    private void clearFilters() {
        searchField.setText("");
        modalityFilter.setSelectedIndex(0);
        stateFilter.setSelectedIndex(0);
        emitFilter();
    }

    private String selectedModality() {
        Object selected = modalityFilter.getSelectedItem();
        if (selected == null || modalityFilter.getSelectedIndex() <= 0) {
            return "";
        }
        return selected.toString();
    }

    private Boolean selectedActiveState() {
        return switch (stateFilter.getSelectedIndex()) {
            case 1 -> Boolean.TRUE;
            case 2 -> Boolean.FALSE;
            default -> null;
        };
    }

    private void submitForm() {
        hideFormError();

        String name = nameField.getText().trim();
        String type = readModality();
        int duration = ((Number) durationSpinner.getValue()).intValue();
        String preparation = preparationArea.getText().trim();
        boolean contrast = contrastCheck.isSelected();
        boolean consent = consentCheck.isSelected();

        if (editingProcedure == null) {
            if (saveNewHandler != null) {
                saveNewHandler.accept(new ProcedureCreateRequest(
                        name, type, duration, preparation, contrast, consent));
            }
        } else if (saveUpdateHandler != null) {
            saveUpdateHandler.accept(editingProcedure.id(), new ProcedureUpdateRequest(
                    name, type, duration, preparation, contrast, consent,
                    editingProcedure.active()));
        }
    }

    private String readModality() {
        Object value = modalityField.isEditable()
                ? modalityField.getEditor().getItem()
                : modalityField.getSelectedItem();
        return value == null ? "" : value.toString().trim();
    }

    private void setModalityText(String text) {
        modalityField.setSelectedItem(text);
        if (modalityField.isEditable()) {
            modalityField.getEditor().setItem(text);
        }
    }

    private void updateModalitySuggestions(List<String> modalities) {
        boolean previous = updatingModalities;
        updatingModalities = true;
        try {
            String current = readModality();
            modalityField.removeAllItems();
            if (modalities != null) {
                for (String modality : modalities) {
                    if (modality != null && !modality.isBlank()) {
                        modalityField.addItem(modality);
                    }
                }
            }
            setModalityText(current);
        } finally {
            updatingModalities = previous;
        }
    }

    private void showFormError(String message) {
        formErrorLabel.setText(message);
        formErrorLabel.setForeground(UiTheme.ERROR_TEXT);
        formErrorLabel.setVisible(true);
        formErrorLabel.revalidate();
    }

    private void hideFormError() {
        if (formErrorLabel != null) {
            formErrorLabel.setText("");
            formErrorLabel.setVisible(false);
        }
    }

    private void showBanner(String message, BannerType type) {
        if (bannerPanel == null || bannerLabel == null) {
            return;
        }

        Color background;
        Color foreground;
        Color border;
        switch (type) {
            case SUCCESS -> {
                background = UiTheme.SUCCESS_BG;
                foreground = UiTheme.SUCCESS_TEXT;
                border = UiTheme.SUCCESS_BORDER;
            }
            case WARNING -> {
                background = UiTheme.WARNING_BG;
                foreground = UiTheme.WARNING_TEXT;
                border = UiTheme.WARNING_BORDER;
            }
            default -> {
                background = UiTheme.ERROR_BG;
                foreground = UiTheme.ERROR_TEXT;
                border = UiTheme.ERROR_BORDER;
            }
        }

        bannerPanel.setBackground(background);
        bannerPanel.setBorder(new LineBorder(border, 1, true));
        bannerLabel.setForeground(foreground);
        bannerLabel.setText(message);
        bannerPanel.setVisible(true);
        bannerPanel.revalidate();
        bannerPanel.repaint();
    }

    private ProcedureModel getSelectedProcedure() {
        int row = proceduresTable.getSelectedRow();
        return row >= 0 ? tableModel.getProcedureAt(row) : null;
    }

    private void updateCountLabel() {
        countLabel.setText("Mostrando " + tableModel.getDisplayedProceduresCount()
                + " de " + tableModel.getTotalProceduresCount() + " tipos de prueba");
    }

    // ------------------------------------------------------------------
    // Implementación de ProcedureCatalogView
    // ------------------------------------------------------------------

    @Override
    public void render() {
        revalidate();
        repaint();
    }

    @Override
    public void displayProcedures(List<ProcedureModel> procedures) {
        tableModel.setProcedures(procedures);
        updateCountLabel();
        emptyLabel.setVisible(tableModel.getRowCount() == 0);
    }

    @Override
    public void setAvailableModalities(List<String> modalities) {
        if (modalityFilter == null) {
            return;
        }

        boolean previous = updatingModalities;
        updatingModalities = true;
        try {
            Object selected = modalityFilter.getSelectedItem();
            modalityFilter.removeAllItems();
            modalityFilter.addItem("Todas");
            if (modalities != null) {
                for (String modality : modalities) {
                    if (modality != null && !modality.isBlank()) {
                        modalityFilter.addItem(modality);
                    }
                }
            }
            if (selected != null) {
                modalityFilter.setSelectedItem(selected);
            }
        } finally {
            updatingModalities = previous;
        }

        updateModalitySuggestions(modalities);
    }

    @Override
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        if (createButton != null) {
            createButton.setVisible(!readOnly);
        }
        if (proceduresTable != null) {
            proceduresTable.repaint();
        }
    }

    @Override
    public void setLoading(boolean loading) {
        this.loading = loading;
        setCursor(Cursor.getPredefinedCursor(loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));

        if (searchButton != null) searchButton.setEnabled(!loading);
        if (clearButton != null) clearButton.setEnabled(!loading);
        if (refreshButton != null) refreshButton.setEnabled(!loading);
        if (createButton != null) createButton.setEnabled(!loading && !readOnly);
        if (saveButton != null) saveButton.setEnabled(!loading);
        if (proceduresTable != null) proceduresTable.setEnabled(!loading);
    }

    @Override
    public void showSuccessMessage(String message) {
        showBanner(message, BannerType.SUCCESS);
    }

    @Override
    public void showErrorMessage(String message) {
        if (formVisible) {
            showFormError(message);
        } else {
            showBanner(message, BannerType.ERROR);
        }
    }

    @Override
    public void showWarningMessage(String message) {
        showBanner(message, BannerType.WARNING);
    }

    @Override
    public void promptDeactivateConfirmation(ProcedureModel procedure, Runnable onConfirm) {
        String name = procedure != null && !procedure.name().isBlank()
                ? procedure.name()
                : "este tipo de prueba";

        int option = JOptionPane.showConfirmDialog(
                this,
                "¿Desea desactivar \"" + name + "\"?\nEl registro se conservará como inactivo.",
                "Dar de baja tipo de prueba",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (option == JOptionPane.YES_OPTION && onConfirm != null) {
            onConfirm.run();
        }
    }

    @Override
    public void openCreateProcedureDialog(List<String> modalities) {
        editingProcedure = null;
        formTitleLabel.setText("Nuevo tipo de prueba");
        nameField.setText("");
        setModalityText("");
        durationSpinner.setValue(15);
        preparationArea.setText("");
        contrastCheck.setSelected(false);
        consentCheck.setSelected(false);
        updateModalitySuggestions(modalities);
        hideFormError();
        showFormCard();
        nameField.requestFocusInWindow();
    }

    @Override
    public void openEditProcedureDialog(ProcedureModel procedure, List<String> modalities) {
        if (procedure == null) {
            return;
        }

        editingProcedure = procedure;
        formTitleLabel.setText("Editar tipo de prueba");
        nameField.setText(procedure.name());
        setModalityText(procedure.type());
        durationSpinner.setValue(clampDuration(procedure.estimatedDuration()));
        preparationArea.setText(procedure.priorPreparation());
        contrastCheck.setSelected(procedure.requiresContrast());
        consentCheck.setSelected(procedure.requiresConsent());
        updateModalitySuggestions(modalities);
        hideFormError();
        showFormCard();
        nameField.requestFocusInWindow();
    }

    private int clampDuration(Integer duration) {
        if (duration == null) {
            return 15;
        }
        return Math.max(1, Math.min(240, duration));
    }

    private void showFormCard() {
        formVisible = true;
        cardLayout.show(cards, CARD_FORM);
    }

    @Override
    public void closeProcedureDialog() {
        formVisible = false;
        editingProcedure = null;
        hideFormError();
        cardLayout.show(cards, CARD_LIST);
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
    public void onEditRequested(Consumer<ProcedureModel> handler) {
        this.editHandler = handler;
    }

    @Override
    public void onDeactivateRequested(Consumer<ProcedureModel> handler) {
        this.deactivateHandler = handler;
    }

    @Override
    public void onFilterChanged(Consumer<ProcedureFilter> handler) {
        this.filterHandler = handler;
    }

    @Override
    public void onSaveNewProcedure(Consumer<ProcedureCreateRequest> handler) {
        this.saveNewHandler = handler;
    }

    @Override
    public void onSaveUpdatedProcedure(BiConsumer<Long, ProcedureUpdateRequest> handler) {
        this.saveUpdateHandler = handler;
    }

    // ------------------------------------------------------------------
    // Acciones de fila
    // ------------------------------------------------------------------

    private enum BannerType {
        SUCCESS, WARNING, ERROR
    }

    private final class ActionsCellRenderer implements TableCellRenderer {

        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        private final JButton editButton = actionButton(
                UiTheme.ICON_EDIT, new Color(0x2563EB), new Color(0xEFF6FF), new Color(0xBFDBFE));
        private final JButton deactivateButton = actionButton(
                "block", new Color(0xDC2626), new Color(0xFEF2F2), new Color(0xFECACA));

        private ActionsCellRenderer() {
            panel.setOpaque(true);
            panel.add(editButton);
            panel.add(deactivateButton);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            ProcedureModel procedure = value instanceof ProcedureModel model ? model : null;
            editButton.setEnabled(!readOnly);
            deactivateButton.setEnabled(!readOnly && procedure != null && procedure.active());
            return panel;
        }
    }

    private final class ActionsCellEditor extends AbstractCellEditor implements TableCellEditor {

        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        private final JButton editButton = actionButton(
                UiTheme.ICON_EDIT, new Color(0x2563EB), new Color(0xEFF6FF), new Color(0xBFDBFE));
        private final JButton deactivateButton = actionButton(
                "block", new Color(0xDC2626), new Color(0xFEF2F2), new Color(0xFECACA));
        private ProcedureModel currentProcedure;

        private ActionsCellEditor() {
            panel.setOpaque(true);
            panel.setBackground(Color.WHITE);

            editButton.addActionListener(event -> {
                fireEditingStopped();
                if (!readOnly && currentProcedure != null && editHandler != null) {
                    editHandler.accept(currentProcedure);
                }
            });

            deactivateButton.addActionListener(event -> {
                fireEditingStopped();
                if (!readOnly && currentProcedure != null && deactivateHandler != null) {
                    deactivateHandler.accept(currentProcedure);
                }
            });

            panel.add(editButton);
            panel.add(deactivateButton);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentProcedure = value instanceof ProcedureModel model ? model : null;
            editButton.setEnabled(!readOnly);
            deactivateButton.setEnabled(!readOnly && currentProcedure != null && currentProcedure.active());
            panel.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return currentProcedure;
        }
    }

    private static JButton actionButton(String iconName, Color foreground,
                                        Color background, Color border) {
        JButton button = new JButton(new MaterialIcon(iconName, 16, foreground)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    if (!isEnabled()) {
                        g2.setColor(new Color(0xF3F4F6));
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                        g2.setColor(new Color(0xE5E7EB));
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                    } else {
                        Color current = getModel().isPressed() || getModel().isRollover()
                                ? border
                                : background;
                        g2.setColor(current);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                        g2.setColor(border);
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                    }
                } finally {
                    g2.dispose();
                }
                super.paintComponent(graphics);
            }
        };

        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setPreferredSize(new Dimension(32, 32));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
