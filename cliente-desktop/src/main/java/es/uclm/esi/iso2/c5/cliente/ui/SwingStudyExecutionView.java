package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.StudyExecutionController;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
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
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalDateTime;

/**
 * Vista Swing pasiva (Humble View) para CU-MED-05, con paridad visual y de navegación
 * respecto a cliente-web (D-030, D-031): reemplaza la vista del dashboard e incluye
 * cabecera, botón de cerrar sesión, breadcrumbs y selector de fecha/hora.
 */
public class SwingStudyExecutionView extends JFrame implements StudyExecutionView {

    private static final Color CARD_BORDER = new Color(0xE2E8F0);
    private static final Color BADGE_BORDER = new Color(0xBAE6FD);

    private final SessionToken session;
    private final Runnable onBack;
    private final Runnable onLogout;
    private StudyExecutionController controller;

    private final JPanel feedbackBanner = new JPanel(new BorderLayout(8, 0));
    private final JLabel feedbackLabel = new JLabel();

    private final JTextField appointmentIdField = new JTextField(18);
    private final DateTimePicker executedAtPicker = new DateTimePicker();
    private final JTextField dicomStudyUidField = new JTextField(40);
    private final JLabel dicomUidCounter = new JLabel("0 / 128");

    private final JCheckBox hasIncidentsCheckbox =
            new JCheckBox("Se han producido incidencias durante la realización de la prueba");
    private final JPanel incidentPanel = new JPanel(new BorderLayout(4, 4));
    private final JTextArea incidentDescriptionArea = new JTextArea(3, 40);
    private final JLabel incidentCounter = new JLabel("0 / 2000");

    private final JTextArea technicalNotesArea = new JTextArea(3, 40);
    private final JLabel notesCounter = new JLabel("0 / 2000");

    private final RoundedButton resetButton = RoundedButton.lightBlue("Limpiar", null);
    private final RoundedButton submitButton = RoundedButton.primary("Registrar ejecución");

    public SwingStudyExecutionView(SessionToken session, Runnable onBack, Runnable onLogout) {
        super("Realización de pruebas - Servicio de Radiodiagnóstico");
        this.session = session;
        this.onBack = onBack;
        this.onLogout = onLogout;
        buildUi();
    }

    public void setController(StudyExecutionController controller) {
        this.controller = controller;
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 720));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        // Contenedor centrado con ancho máximo similar al de cliente-web (~920px)
        JPanel outerWrapper = new JPanel(new GridBagLayout());
        outerWrapper.setBackground(UiTheme.BACKGROUND);
        outerWrapper.setBorder(new EmptyBorder(20, 32, 32, 32));

        JPanel contentWrapper = new JPanel();
        contentWrapper.setLayout(new BoxLayout(contentWrapper, BoxLayout.Y_AXIS));
        contentWrapper.setOpaque(false);
        contentWrapper.setMaximumSize(new Dimension(920, Integer.MAX_VALUE));

        contentWrapper.add(buildBreadcrumbs());
        contentWrapper.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("Registrar realización de prueba e incidencias");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Documente la ejecución técnica de la cita programada, el identificador del estudio DICOM y cualquier incidencia operativa o técnica ocurrida en sala.");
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

        contentWrapper.add(buildFormCard());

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

        JLabel current = new JLabel("Realización de pruebas");
        current.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        current.setForeground(UiTheme.TEXT);

        breadcrumbs.add(backBtn);
        breadcrumbs.add(sep);
        breadcrumbs.add(current);
        return breadcrumbs;
    }

    private JPanel buildFormCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBackground(UiTheme.CARD_BACKGROUND);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));

        JPanel cardHeader = new JPanel();
        cardHeader.setLayout(new BoxLayout(cardHeader, BoxLayout.Y_AXIS));
        cardHeader.setOpaque(false);
        JLabel cardTitle = new JLabel("Datos de realización técnica");
        cardTitle.setFont(UiTheme.FONT_SECTION);
        cardTitle.setForeground(UiTheme.TEXT);
        JLabel cardSub = new JLabel("Los campos marcados con * son obligatorios.");
        cardSub.setFont(UiTheme.FONT_SMALL);
        cardSub.setForeground(UiTheme.TEXT_MUTED);
        cardHeader.add(cardTitle);
        cardHeader.add(Box.createVerticalStrut(2));
        cardHeader.add(cardSub);
        cardHeader.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, CARD_BORDER),
                new EmptyBorder(0, 0, 12, 0)));
        card.add(cardHeader, BorderLayout.NORTH);

        styleTextField(appointmentIdField);
        styleTextField(dicomStudyUidField);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0.5;

        JLabel sec1 = new JLabel("Identificación de cita y estudio DICOM");
        sec1.setFont(UiTheme.FONT_LABEL);
        sec1.setForeground(UiTheme.TEXT);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        form.add(sec1, c);

        c.gridwidth = 1;
        c.gridy++;
        c.gridx = 0;
        form.add(labeledField("ID de Cita *", appointmentIdField,
                "Identificador numérico de la cita en estado SCHEDULED."), c);

        c.gridx = 1;
        form.add(labeledField("Fecha y hora de ejecución *", executedAtPicker,
                "Seleccione fecha en calendario y hora (HH:mm)."), c);

        c.gridx = 0; c.gridy++; c.gridwidth = 2;
        form.add(labeledFieldWithCounter("UID de Estudio DICOM *", dicomStudyUidField,
                "Identificador único del estudio en PACS/RIS.", dicomUidCounter), c);

        c.gridy++;
        JLabel sec2 = new JLabel("Incidencias y notas técnicas");
        sec2.setFont(UiTheme.FONT_LABEL);
        sec2.setForeground(UiTheme.TEXT);
        form.add(sec2, c);

        c.gridy++;
        hasIncidentsCheckbox.setOpaque(false);
        hasIncidentsCheckbox.setFont(UiTheme.FONT_BASE);
        hasIncidentsCheckbox.setForeground(UiTheme.TEXT);
        form.add(hasIncidentsCheckbox, c);

        c.gridy++;
        incidentPanel.setOpaque(false);
        incidentPanel.add(labeledFieldWithCounter("Descripción de la incidencia *",
                styleTextArea(incidentDescriptionArea),
                "Obligatoria si se marca la existencia de incidencias.", incidentCounter), BorderLayout.CENTER);
        incidentPanel.setVisible(false);
        form.add(incidentPanel, c);

        c.gridy++;
        form.add(labeledFieldWithCounter("Notas técnicas (opcional)",
                styleTextArea(technicalNotesArea),
                "Máximo 2000 caracteres.", notesCounter), c);

        card.add(form, BorderLayout.CENTER);

        resetButton.setPreferredSize(new Dimension(110, 38));
        submitButton.setPreferredSize(new Dimension(190, 38));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, CARD_BORDER),
                new EmptyBorder(14, 0, 0, 0)));
        actions.add(resetButton);
        actions.add(submitButton);
        card.add(actions, BorderLayout.SOUTH);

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

    private JScrollPane styleTextArea(JTextArea area) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        area.setForeground(UiTheme.TEXT);
        area.setBackground(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.setPreferredSize(new Dimension(400, 86));
        return scroll;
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

    private JPanel labeledField(String labelText, Component comp, String helpText) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);
        JLabel help = new JLabel(helpText);
        help.setFont(UiTheme.FONT_SMALL);
        help.setForeground(UiTheme.TEXT_MUTED);
        p.add(label, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.add(help, BorderLayout.SOUTH);
        return p;
    }

    private JPanel labeledFieldWithCounter(String labelText, Component comp,
                                           String helpText, JLabel counter) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel help = new JLabel(helpText);
        help.setFont(UiTheme.FONT_SMALL);
        help.setForeground(UiTheme.TEXT_MUTED);
        counter.setFont(UiTheme.FONT_SMALL);
        counter.setForeground(UiTheme.TEXT_MUTED);
        footer.add(help, BorderLayout.WEST);
        footer.add(counter, BorderLayout.EAST);

        p.add(label, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.add(footer, BorderLayout.SOUTH);
        return p;
    }

    private void bindEvents() {
        hasIncidentsCheckbox.addActionListener(e -> {
            incidentPanel.setVisible(hasIncidentsCheckbox.isSelected());
            revalidate();
            repaint();
        });

        attachCounter(dicomStudyUidField, dicomUidCounter, 128);
        attachCounter(incidentDescriptionArea, incidentCounter, 2000);
        attachCounter(technicalNotesArea, notesCounter, 2000);

        resetButton.addActionListener(e -> {
            resetForm();
            feedbackBanner.setVisible(false);
        });

        submitButton.addActionListener(e -> {
            if (controller != null) {
                controller.recordExecution(new StudyExecutionFormInput(
                        appointmentIdField.getText(),
                        executedAtPicker.getIsoDateTime(),
                        hasIncidentsCheckbox.isSelected(),
                        incidentDescriptionArea.getText(),
                        technicalNotesArea.getText(),
                        dicomStudyUidField.getText()));
            }
        });
    }

    private void attachCounter(javax.swing.text.JTextComponent comp, JLabel counter, int max) {
        comp.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
            private void update() {
                counter.setText(comp.getText().length() + " / " + max);
            }
        });
    }

    @Override
    public void setLoading(boolean loading) {
        submitButton.setEnabled(!loading);
        submitButton.setText(loading ? "Registrando..." : "Registrar ejecución");
        resetButton.setEnabled(!loading);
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
    public void showSuccess(StudyExecutionResponseDTO execution) {
        String idText = execution != null && execution.id() != null ? " #" + execution.id() : "";
        String statusText = execution != null && execution.status() != null ? execution.status() : "COMPLETED";
        showBanner("Realización" + idText + " registrada correctamente (estado: " + statusText + ").",
                UiTheme.SUCCESS_BG, UiTheme.SUCCESS_BORDER, UiTheme.SUCCESS_TEXT);
    }

    @Override
    public void resetForm() {
        appointmentIdField.setText("");
        executedAtPicker.setDateTime(LocalDateTime.now());
        dicomStudyUidField.setText("");
        hasIncidentsCheckbox.setSelected(false);
        incidentDescriptionArea.setText("");
        incidentPanel.setVisible(false);
        technicalNotesArea.setText("");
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
}
