package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.ImagingViewerController;
import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista Swing pasiva (Humble View) para CU-MED-07, con paridad visual y de navegación
 * respecto a cliente-web (D-030, D-031): listado de estudios e informes y visor DICOM
 * simulado con metadatos, informe firmado e instancias disponibles.
 */
public class SwingImagingViewerView extends JFrame implements ImagingViewerView {

    private static final Color CARD_BORDER = new Color(0xE2E8F0);
    private static final Color BADGE_BORDER = new Color(0xBAE6FD);
    private static final int MAX_PREVIEW_TILES = 6;

    private final SessionToken session;
    private final Runnable onBack;
    private final Runnable onLogout;
    private ImagingViewerController controller;

    private final JPanel feedbackBanner = new JPanel(new BorderLayout(8, 0));
    private final JLabel feedbackLabel = new JLabel();

    private final JTextField patientIdField = new JTextField(18);
    private final RoundedButton searchButton =
            RoundedButton.primary("Buscar estudios", new MaterialIcon(UiTheme.ICON_SEARCH, 16, Color.WHITE));
    private final RoundedButton clearButton = RoundedButton.lightBlue("Limpiar", null);

    private final JPanel studiesSection = new JPanel(new BorderLayout(0, 12));
    private final JLabel studiesCount = new JLabel(" ");
    private final JLabel studiesEmpty = new JLabel(
            "No hay estudios de imagen registrados para el paciente indicado.");
    private final ImagingStudyTableModel studiesModel = new ImagingStudyTableModel();
    private final JTable studiesTable = new JTable(studiesModel);
    private final JScrollPane studiesScroll = new JScrollPane(studiesTable);

    private final JPanel detailSection = new JPanel(new BorderLayout(0, 12));
    private final JLabel detailUid = new JLabel("—");
    private final JLabel detailPatient = new JLabel("—");
    private final JLabel detailModality = new JLabel("—");
    private final JLabel detailSeries = new JLabel("—");
    private final JLabel detailSignedBy = new JLabel("—");
    private final JLabel detailSignedAt = new JLabel("—");
    private final JTextArea reportArea = new JTextArea(5, 40);
    private final JPanel instanceList = new JPanel();
    private final JPanel previewGrid = new JPanel(new GridLayout(0, 3, 10, 10));

    public SwingImagingViewerView(SessionToken session, Runnable onBack, Runnable onLogout) {
        super("Informes e imágenes DICOM - Servicio de Radiodiagnóstico");
        this.session = session;
        this.onBack = onBack;
        this.onLogout = onLogout;
        buildUi();
    }

    public void setController(ImagingViewerController controller) {
        this.controller = controller;
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 720));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel outerWrapper = new JPanel(new GridBagLayout());
        outerWrapper.setBackground(UiTheme.BACKGROUND);
        outerWrapper.setBorder(new EmptyBorder(20, 32, 32, 32));

        JPanel contentWrapper = new JPanel();
        contentWrapper.setLayout(new BoxLayout(contentWrapper, BoxLayout.Y_AXIS));
        contentWrapper.setOpaque(false);
        contentWrapper.setMaximumSize(new Dimension(960, Integer.MAX_VALUE));

        contentWrapper.add(buildBreadcrumbs());
        contentWrapper.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("Consultar informes e imágenes DICOM");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Localice a un paciente para revisar sus estudios de imagen, el estado de los informes y el detalle del estudio DICOM seleccionado.");
        subtitle.setFont(UiTheme.FONT_SUBTITLE);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        contentWrapper.add(title);
        contentWrapper.add(Box.createVerticalStrut(4));
        contentWrapper.add(subtitle);
        contentWrapper.add(Box.createVerticalStrut(14));

        feedbackBanner.setVisible(false);
        feedbackBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        feedbackLabel.setFont(UiTheme.FONT_BASE);
        feedbackBanner.add(feedbackLabel, BorderLayout.CENTER);
        contentWrapper.add(feedbackBanner);
        contentWrapper.add(Box.createVerticalStrut(12));

        contentWrapper.add(buildSearchCard());
        contentWrapper.add(Box.createVerticalStrut(16));
        contentWrapper.add(buildStudiesCard());
        contentWrapper.add(Box.createVerticalStrut(16));
        contentWrapper.add(buildDetailCard());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        outerWrapper.add(contentWrapper, gbc);

        JScrollPane scroll = new JScrollPane(outerWrapper);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        setContentPane(root);
        bindEvents();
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
        String displayName = session != null && session.name() != null && !session.name().isBlank()
                ? session.name() : "Usuario";
        String roleText = session != null && session.userRole() != null
                ? session.userRole().name() : "";
        JLabel userName = new JLabel(displayName);
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(13.5f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel(roleText);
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

        JLabel current = new JLabel("Informes clínicos");
        current.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        current.setForeground(UiTheme.TEXT);

        breadcrumbs.add(backBtn);
        breadcrumbs.add(sep);
        breadcrumbs.add(current);
        return breadcrumbs;
    }

    private JPanel buildSearchCard() {
        JPanel card = createCard();
        card.setLayout(new BorderLayout(0, 12));

        JLabel cardTitle = new JLabel("Paciente");
        cardTitle.setFont(UiTheme.FONT_SECTION);
        cardTitle.setForeground(UiTheme.TEXT);

        JLabel cardSub = new JLabel(
                "Introduzca el identificador numérico del paciente para recuperar sus estudios de imagen.");
        cardSub.setFont(UiTheme.FONT_SMALL);
        cardSub.setForeground(UiTheme.TEXT_MUTED);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.add(cardTitle);
        header.add(Box.createVerticalStrut(2));
        header.add(cardSub);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, CARD_BORDER),
                new EmptyBorder(0, 0, 12, 0)));
        card.add(header, BorderLayout.NORTH);

        styleTextField(patientIdField);
        patientIdField.setToolTipText("Identificador del paciente (entero positivo)");

        JLabel label = new JLabel("ID de paciente *");
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);

        JPanel fieldPanel = new JPanel(new BorderLayout(0, 5));
        fieldPanel.setOpaque(false);
        fieldPanel.add(label, BorderLayout.NORTH);
        fieldPanel.add(patientIdField, BorderLayout.CENTER);
        JLabel help = new JLabel("Ejemplo: 101");
        help.setFont(UiTheme.FONT_SMALL);
        help.setForeground(UiTheme.TEXT_MUTED);
        fieldPanel.add(help, BorderLayout.SOUTH);

        searchButton.setPreferredSize(new Dimension(170, 38));
        clearButton.setPreferredSize(new Dimension(100, 38));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(searchButton);
        actions.add(clearButton);

        JPanel center = new JPanel(new BorderLayout(16, 0));
        center.setOpaque(false);
        center.add(fieldPanel, BorderLayout.CENTER);
        center.add(actions, BorderLayout.EAST);
        card.add(center, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildStudiesCard() {
        studiesSection.setLayout(new BorderLayout(0, 12));
        studiesSection.setOpaque(false);
        studiesSection.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel card = createCard();
        card.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel cardTitle = new JLabel("Estudios e informes del paciente");
        cardTitle.setFont(UiTheme.FONT_SECTION);
        cardTitle.setForeground(UiTheme.TEXT);
        studiesCount.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        studiesCount.setForeground(UiTheme.PRIMARY);
        header.add(cardTitle, BorderLayout.WEST);
        header.add(studiesCount, BorderLayout.EAST);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, CARD_BORDER),
                new EmptyBorder(0, 0, 12, 0)));
        card.add(header, BorderLayout.NORTH);

        configureStudiesTable();
        studiesScroll.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        studiesScroll.setPreferredSize(new Dimension(860, 190));
        studiesScroll.getVerticalScrollBar().setUnitIncrement(16);

        studiesEmpty.setFont(UiTheme.FONT_BASE);
        studiesEmpty.setForeground(UiTheme.TEXT_MUTED);
        studiesEmpty.setBorder(new EmptyBorder(18, 6, 18, 6));
        studiesEmpty.setVisible(false);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(studiesScroll, BorderLayout.CENTER);
        body.add(studiesEmpty, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);

        JLabel hint = new JLabel("Seleccione un estudio de la tabla para abrir su detalle DICOM e informe.");
        hint.setFont(UiTheme.FONT_SMALL);
        hint.setForeground(UiTheme.TEXT_MUTED);
        card.add(hint, BorderLayout.SOUTH);

        studiesSection.add(card, BorderLayout.CENTER);
        studiesSection.setVisible(false);
        return studiesSection;
    }

    private JPanel buildDetailCard() {
        detailSection.setLayout(new BorderLayout(0, 12));
        detailSection.setOpaque(false);
        detailSection.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel card = createCard();
        card.setLayout(new BorderLayout(0, 14));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel cardTitle = new JLabel("Estudio DICOM e informe");
        cardTitle.setFont(UiTheme.FONT_SECTION);
        cardTitle.setForeground(UiTheme.TEXT);

        RoundedButton backToStudies = RoundedButton.lightBlue("Volver al listado", null);
        backToStudies.setPreferredSize(new Dimension(150, 32));
        backToStudies.addActionListener(e -> {
            detailSection.setVisible(false);
            revalidate();
            repaint();
        });
        header.add(cardTitle, BorderLayout.WEST);
        header.add(backToStudies, BorderLayout.EAST);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, CARD_BORDER),
                new EmptyBorder(0, 0, 12, 0)));
        card.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.add(buildMetadataPanel());
        content.add(Box.createVerticalStrut(14));
        content.add(sectionLabel("Informe radiológico"));
        content.add(Box.createVerticalStrut(6));
        content.add(styleReportArea());
        content.add(Box.createVerticalStrut(14));
        content.add(sectionLabel("Instancias DICOM disponibles"));
        content.add(Box.createVerticalStrut(6));
        instanceList.setOpaque(false);
        instanceList.setLayout(new BoxLayout(instanceList, BoxLayout.Y_AXIS));
        content.add(instanceList);
        content.add(Box.createVerticalStrut(14));
        content.add(sectionLabel("Visor DICOM (vista previa)"));
        content.add(Box.createVerticalStrut(6));
        previewGrid.setOpaque(false);
        content.add(previewGrid);

        card.add(content, BorderLayout.CENTER);
        detailSection.add(card, BorderLayout.CENTER);
        detailSection.setVisible(false);
        return detailSection;
    }

    private JPanel buildMetadataPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createLineBorder(CARD_BORDER));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 12, 8, 12);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0.5;

        addMetadataRow(panel, c, 0, 0, "UID del estudio", detailUid);
        addMetadataRow(panel, c, 1, 0, "Paciente", detailPatient);
        addMetadataRow(panel, c, 0, 1, "Modalidad", detailModality);
        addMetadataRow(panel, c, 1, 1, "Series", detailSeries);
        addMetadataRow(panel, c, 0, 2, "Firmado por", detailSignedBy);
        addMetadataRow(panel, c, 1, 2, "Firmado el", detailSignedAt);

        return panel;
    }

    private void addMetadataRow(JPanel panel, GridBagConstraints c,
                                int column, int row, String labelText, JLabel value) {
        JPanel cell = new JPanel(new BorderLayout(0, 2));
        cell.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        label.setForeground(UiTheme.TEXT_MUTED);
        value.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        value.setForeground(UiTheme.TEXT);
        cell.add(label, BorderLayout.NORTH);
        cell.add(value, BorderLayout.CENTER);

        c.gridx = column;
        c.gridy = row;
        panel.add(cell, c);
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JScrollPane styleReportArea() {
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        reportArea.setForeground(UiTheme.TEXT);
        reportArea.setBackground(new Color(0xF8FAFC));
        reportArea.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(reportArea);
        scroll.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        scroll.setPreferredSize(new Dimension(860, 120));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        return scroll;
    }

    private void configureStudiesTable() {
        studiesTable.setFont(UiTheme.FONT_BASE.deriveFont(13f));
        studiesTable.setRowHeight(32);
        studiesTable.setFillsViewportHeight(true);
        studiesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        studiesTable.setShowVerticalLines(false);
        studiesTable.setGridColor(CARD_BORDER);
        studiesTable.getTableHeader().setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        studiesTable.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        studiesTable.getTableHeader().setBackground(new Color(0xF8FAFC));
        studiesTable.setSelectionBackground(new Color(0xE0F2FE));
        studiesTable.setSelectionForeground(UiTheme.TEXT);
        studiesTable.setAutoCreateRowSorter(false);
        studiesTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        studiesTable.getColumnModel().getColumn(1).setPreferredWidth(300);
        studiesTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        studiesTable.getColumnModel().getColumn(3).setPreferredWidth(90);
    }

    private JPanel createCard() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBackground(UiTheme.CARD_BACKGROUND);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));
        return card;
    }

    private void styleTextField(JTextField field) {
        field.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        field.setForeground(UiTheme.TEXT);
        field.setBackground(Color.WHITE);
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private JPanel createIconBadge(Color bg, Color borderColor, int size, int arc) {
        JPanel badge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                    if (borderColor != null) {
                        g2.setColor(borderColor);
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(size, size));
        badge.setMinimumSize(new Dimension(size, size));
        return badge;
    }

    private void bindEvents() {
        searchButton.addActionListener(e -> {
            if (controller != null) {
                controller.loadPatientStudies(patientIdField.getText());
            }
        });

        patientIdField.addActionListener(e -> {
            if (controller != null) {
                controller.loadPatientStudies(patientIdField.getText());
            }
        });

        clearButton.addActionListener(e -> resetView());

        studiesTable.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting() || controller == null) {
                return;
            }
            int row = studiesTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            ImagingStudySummaryDTO study = studiesModel.getStudyAt(row);
            if (study != null && study.studyUid() != null && !study.studyUid().isBlank()) {
                controller.loadDicomStudy(study.studyUid());
            }
        });
    }

    private void resetView() {
        patientIdField.setText("");
        studiesModel.setStudies(List.of());
        studiesCount.setText(" ");
        studiesSection.setVisible(false);
        detailSection.setVisible(false);
        feedbackBanner.setVisible(false);
        revalidate();
        repaint();
    }

    @Override
    public void setLoading(boolean loading) {
        searchButton.setEnabled(!loading);
        searchButton.setText(loading ? "Buscando..." : "Buscar estudios");
        clearButton.setEnabled(!loading);
        studiesTable.setEnabled(!loading);
    }

    @Override
    public void showValidationError(String message) {
        showBanner(message, UiTheme.ERROR_BG, UiTheme.ERROR_BORDER, UiTheme.ERROR_TEXT);
    }

    @Override
    public void showError(String message) {
        showBanner(message, UiTheme.ERROR_BG, UiTheme.ERROR_BORDER, UiTheme.ERROR_TEXT);
    }

    @Override
    public void displayStudies(List<ImagingStudySummaryDTO> studies) {
        List<ImagingStudySummaryDTO> safeStudies = studies == null ? List.of() : studies;
        studiesModel.setStudies(safeStudies);
        studiesSection.setVisible(true);
        detailSection.setVisible(false);
        feedbackBanner.setVisible(false);

        int count = safeStudies.size();
        studiesCount.setText(count == 1 ? "1 estudio" : count + " estudios");
        studiesScroll.setVisible(count > 0);
        studiesEmpty.setVisible(count == 0);

        revalidate();
        repaint();
    }

    @Override
    public void displayDicomStudy(DicomStudyDetailDTO detail) {
        detailSection.setVisible(true);
        if (detail == null) {
            detailUid.setText("—");
            detailPatient.setText("—");
            detailModality.setText("—");
            detailSeries.setText("—");
            detailSignedBy.setText("—");
            detailSignedAt.setText("—");
            reportArea.setText("");
            renderInstanceUrls(List.of());
            renderPreviewTiles(List.of());
        } else {
            detailUid.setText(textOrDash(detail.studyUid()));
            detailPatient.setText(textOrDash(detail.patientId()));
            detailModality.setText(textOrDash(detail.modality()));
            detailSeries.setText(detail.seriesCount() == null
                    ? "—" : detail.seriesCount() + " series");
            detailSignedBy.setText(textOrDash(detail.signedBy()));
            detailSignedAt.setText(textOrDash(detail.signedAt()));
            reportArea.setText(textOrDash(detail.reportText()));
            reportArea.setCaretPosition(0);
            List<String> urls = detail.instanceUrls() == null ? List.of() : detail.instanceUrls();
            renderInstanceUrls(urls);
            renderPreviewTiles(urls);
        }
        revalidate();
        repaint();
    }

    private void renderInstanceUrls(List<String> urls) {
        instanceList.removeAll();
        if (urls.isEmpty()) {
            JLabel empty = new JLabel("Sin instancias DICOM disponibles.");
            empty.setFont(UiTheme.FONT_SMALL);
            empty.setForeground(UiTheme.TEXT_MUTED);
            instanceList.add(empty);
        } else {
            for (int i = 0; i < urls.size(); i++) {
                JLabel url = new JLabel((i + 1) + ". " + textOrDash(urls.get(i)));
                url.setFont(UiTheme.FONT_SMALL);
                url.setForeground(UiTheme.TEXT_MUTED);
                url.setBorder(new EmptyBorder(2, 0, 2, 0));
                instanceList.add(url);
            }
        }
        instanceList.revalidate();
        instanceList.repaint();
    }

    private void renderPreviewTiles(List<String> urls) {
        previewGrid.removeAll();
        if (urls.isEmpty()) {
            previewGrid.add(buildPreviewTile(0));
        } else {
            int shown = Math.min(urls.size(), MAX_PREVIEW_TILES);
            for (int i = 0; i < shown; i++) {
                previewGrid.add(buildPreviewTile(i + 1));
            }
            if (urls.size() > MAX_PREVIEW_TILES) {
                JLabel more = new JLabel("+" + (urls.size() - MAX_PREVIEW_TILES)
                        + " instancias adicionales");
                more.setFont(UiTheme.FONT_SMALL);
                more.setForeground(UiTheme.TEXT_MUTED);
                previewGrid.add(more);
            }
        }
        previewGrid.revalidate();
        previewGrid.repaint();
    }

    private JPanel buildPreviewTile(int number) {
        JPanel tile = new JPanel(new BorderLayout(0, 6));
        tile.setBackground(new Color(0x0F172A));
        tile.setBorder(new EmptyBorder(14, 10, 14, 10));
        tile.setPreferredSize(new Dimension(220, 120));

        String title = number > 0 ? "Instancia " + number : "Sin instancias";
        JLabel icon = new JLabel(new MaterialIcon(UiTheme.ICON_IMAGE, 28, new Color(0x38BDF8)));
        icon.setHorizontalAlignment(JLabel.CENTER);
        JLabel text = new JLabel("<html><div style='text-align:center;color:#E2E8F0;'>"
                + title
                + "<br><span style='color:#94A3B8;font-size:10px;'>Vista previa no disponible</span></div></html>");
        text.setHorizontalAlignment(JLabel.CENTER);

        tile.add(icon, BorderLayout.NORTH);
        tile.add(text, BorderLayout.CENTER);
        return tile;
    }

    private void showBanner(String message, Color bg, Color border, Color fg) {
        feedbackBanner.setBackground(bg);
        feedbackBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        feedbackLabel.setForeground(fg);
        feedbackLabel.setText(message);
        feedbackBanner.setVisible(true);
        revalidate();
        repaint();
    }

    private static String textOrDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private static String textOrDash(Object value) {
        return value == null ? "—" : String.valueOf(value);
    }

    /**
     * Modelo de tabla de solo lectura para el listado de estudios e informes.
     */
    static final class ImagingStudyTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Fecha", "Tipo de prueba", "Estado informe", "Imágenes"
        };

        private List<ImagingStudySummaryDTO> studies = new ArrayList<>();

        void setStudies(List<ImagingStudySummaryDTO> studies) {
            this.studies = studies == null ? new ArrayList<>() : new ArrayList<>(studies);
            fireTableDataChanged();
        }

        ImagingStudySummaryDTO getStudyAt(int row) {
            if (row < 0 || row >= studies.size()) {
                return null;
            }
            return studies.get(row);
        }

        @Override
        public int getRowCount() {
            return studies.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ImagingStudySummaryDTO study = studies.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> textOrDash(study.studyDate());
                case 1 -> textOrDash(study.testTypeName());
                case 2 -> textOrDash(study.reportStatus());
                case 3 -> study.dicomImageCount() == null ? "—" : study.dicomImageCount();
                default -> "";
            };
        }
    }
}
