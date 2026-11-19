package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Pantalla de login del cliente de escritorio (frontera de presentación).
 *
 * Implementa las responsabilidades de {@code LoginView} del diagrama de
 * clases de diseño: renderizado del formulario, notificación del envío,
 * mensajes de error/bloqueo, estado de carga y navegación a la vista principal.
 * Toda la interacción con Swing se realiza en el Event Dispatch Thread.
 */
public class SwingLoginView extends JFrame implements LoginView {

    private static final int FIELD_HEIGHT = 40;
    private static final int CARD_WIDTH = 420;

    private final Navigator navigator;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton togglePasswordButton = new JButton("Mostrar");
    private final JButton submitButton = RoundedButton.primary("Iniciar Sesión");
    private final JButton forgotPasswordButton = new JButton("¿Olvidó su contraseña? (Restablecer acceso)");

    private final JPanel feedbackPanel = new JPanel(new BorderLayout(8, 0));
    private final JLabel feedbackIcon = new JLabel("✕");
    private final JTextArea feedbackText = new JTextArea();

    private final char defaultEchoChar;

    private BiConsumer<String, char[]> submitHandler;

    public SwingLoginView(Navigator navigator) {
        super("Acceso al Sistema - Servicio de Radiodiagnóstico");
        this.navigator = Objects.requireNonNull(navigator, "navigator");
        this.defaultEchoChar = passwordField.getEchoChar();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(500, 700));
        setSize(520, 740);
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(submitButton);

        bindEvents();
        configureAccessibility();
    }

    @Override
    public void render() {
        SwingUtilities.invokeLater(() -> {
            usernameField.requestFocusInWindow();
            revalidate();
            repaint();
        });
    }

    @Override
    public void onLoginSubmit(BiConsumer<String, char[]> handler) {
        this.submitHandler = handler;
    }

    @Override
    public void showErrorMessage(String message) {
        displayFeedback(message, UiTheme.ERROR_BG, UiTheme.ERROR_TEXT, UiTheme.ERROR_BORDER, "✕");
    }

    @Override
    public void showBlockedMessage(String message) {
        displayFeedback(message, UiTheme.WARNING_BG, UiTheme.WARNING_TEXT, UiTheme.WARNING_BORDER, "⚠");
    }

    @Override
    public void setLoading(boolean loading) {
        usernameField.setEnabled(!loading);
        passwordField.setEnabled(!loading);
        togglePasswordButton.setEnabled(!loading);
        submitButton.setEnabled(!loading);
        forgotPasswordButton.setEnabled(!loading);
        submitButton.setText(loading ? "Verificando..." : "Iniciar Sesión");
        setCursor(loading
                ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
                : Cursor.getDefaultCursor());

        if (loading) {
            hideFeedback();
        }
    }

    @Override
    public void clearPassword() {
        passwordField.setText("");
        passwordField.requestFocusInWindow();
    }

    @Override
    public void navigateTo(SessionToken session) {
        navigator.navigateTo(session);
        dispose();
    }

    @Override
    public void disposeView() {
        dispose();
    }

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.setBorder(new EmptyBorder(20, 24, 16, 24));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.weighty = 1;
        constraints.anchor = GridBagConstraints.CENTER;
        center.add(buildCard(), constraints);

        root.add(center, BorderLayout.CENTER);
        root.add(buildSecurityFooter(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiTheme.CARD_BACKGROUND);
        card.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(28, 28, 28, 28)));
        card.setPreferredSize(new Dimension(CARD_WIDTH, 600));
        card.setMaximumSize(new Dimension(CARD_WIDTH, 600));

        card.add(verticalGlue());
        card.add(buildHeader());
        card.add(verticalStrut(24));

        JLabel usernameLabel = new JLabel("Usuario / Identificador");
        usernameLabel.setFont(UiTheme.FONT_LABEL);
        usernameLabel.setForeground(UiTheme.TEXT);
        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(usernameLabel);
        card.add(verticalStrut(6));

        styleTextField(usernameField);
        usernameField.setToolTipText("Ej. doctor.garcia");
        card.add(usernameField);
        card.add(verticalStrut(14));

        JLabel passwordLabel = new JLabel("Contraseña");
        passwordLabel.setFont(UiTheme.FONT_LABEL);
        passwordLabel.setForeground(UiTheme.TEXT);
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passwordLabel);
        card.add(verticalStrut(6));

        styleTextField(passwordField);
        styleToggleButton();
        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(togglePasswordButton, BorderLayout.EAST);
        card.add(passwordRow);

        card.add(verticalStrut(12));
        configureFeedbackPanel();
        card.add(feedbackPanel);

        card.add(verticalStrut(8));
        submitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitButton.setPreferredSize(new Dimension(100, 48));
        submitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        card.add(submitButton);

        card.add(verticalStrut(10));
        styleLinkButton();
        card.add(forgotPasswordButton);

        card.add(verticalGlue());
        return card;
    }

    /**
     * Crea un espaciador vertical alineado a la izquierda. Es imprescindible que
     * todos los hijos directos de la tarjeta compartan la misma alineación
     * horizontal; de lo contrario {@link BoxLayout} desplaza el contenido.
     */
    private static Component verticalStrut(int height) {
        JComponent strut = (JComponent) Box.createVerticalStrut(height);
        strut.setAlignmentX(Component.LEFT_ALIGNMENT);
        return strut;
    }

    /**
     * Crea un resorte vertical alineado a la izquierda para centrar el bloque
     * de contenido dentro de la tarjeta.
     */
    private static Component verticalGlue() {
        JComponent glue = (JComponent) Box.createVerticalGlue();
        glue.setAlignmentX(Component.LEFT_ALIGNMENT);
        return glue;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel iconBadge = new JPanel(new java.awt.GridBagLayout()) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                try {
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0xE0F2FE));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.setColor(new Color(0xBAE6FD));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                } finally {
                    g2.dispose();
                }
            }
        };
        iconBadge.setOpaque(false);
        iconBadge.setPreferredSize(new Dimension(52, 52));
        iconBadge.setMaximumSize(new Dimension(52, 52));
        iconBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconBadge.add(new JLabel(new MaterialIcon("local_hospital", 28, UiTheme.PRIMARY)));

        JLabel title = new JLabel("Hospital General");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Servicio de Radiodiagnóstico");
        subtitle.setFont(UiTheme.FONT_SUBTITLE);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(iconBadge);
        header.add(Box.createVerticalStrut(10));
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        Dimension preferred = header.getPreferredSize();
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
        return header;
    }

    private void configureFeedbackPanel() {
        feedbackPanel.setOpaque(true);
        feedbackPanel.setVisible(false);
        feedbackPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        feedbackPanel.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.ERROR_BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)));

        feedbackIcon.setFont(UiTheme.FONT_BOLD.deriveFont(Font.PLAIN, 16f));
        feedbackIcon.setVerticalAlignment(SwingConstants.TOP);
        feedbackIcon.setForeground(UiTheme.ERROR_TEXT);

        feedbackText.setEditable(false);
        feedbackText.setFocusable(false);
        feedbackText.setOpaque(false);
        feedbackText.setLineWrap(true);
        feedbackText.setWrapStyleWord(true);
        feedbackText.setRows(2);
        feedbackText.setFont(UiTheme.FONT_SMALL);
        feedbackText.setForeground(UiTheme.ERROR_TEXT);
        feedbackText.setBorder(BorderFactory.createEmptyBorder());

        feedbackPanel.add(feedbackIcon, BorderLayout.WEST);
        feedbackPanel.add(feedbackText, BorderLayout.CENTER);
    }

    private void styleTextField(JTextField field) {
        field.setFont(UiTheme.FONT_BASE);
        field.setForeground(UiTheme.TEXT);
        field.setBackground(Color.WHITE);
        field.setCaretColor(UiTheme.TEXT);
        field.setPreferredSize(new Dimension(100, FIELD_HEIGHT));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setBorder(fieldBorder(UiTheme.BORDER));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                field.setBorder(fieldBorder(UiTheme.PRIMARY));
            }

            @Override
            public void focusLost(FocusEvent event) {
                field.setBorder(fieldBorder(UiTheme.BORDER));
            }
        });
    }

    private static CompoundBorder fieldBorder(Color color) {
        return new CompoundBorder(
                new LineBorder(color, 1, true),
                new EmptyBorder(8, 10, 8, 10));
    }

    private void styleToggleButton() {
        togglePasswordButton.setFont(UiTheme.FONT_SMALL);
        togglePasswordButton.setForeground(UiTheme.PRIMARY);
        togglePasswordButton.setBackground(Color.WHITE);
        togglePasswordButton.setBorder(new LineBorder(UiTheme.BORDER, 1, true));
        togglePasswordButton.setFocusPainted(false);
        togglePasswordButton.setContentAreaFilled(false);
        togglePasswordButton.setOpaque(false);
        togglePasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        togglePasswordButton.setPreferredSize(new Dimension(82, FIELD_HEIGHT));
        togglePasswordButton.setMargin(new Insets(0, 4, 0, 4));
        togglePasswordButton.setToolTipText("Mostrar u ocultar la contraseña");
    }

    private void styleLinkButton() {
        forgotPasswordButton.setFont(UiTheme.FONT_SMALL);
        forgotPasswordButton.setForeground(UiTheme.PRIMARY);
        forgotPasswordButton.setBorderPainted(false);
        forgotPasswordButton.setContentAreaFilled(false);
        forgotPasswordButton.setFocusPainted(false);
        forgotPasswordButton.setOpaque(false);
        forgotPasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotPasswordButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        forgotPasswordButton.setHorizontalAlignment(SwingConstants.CENTER);
        forgotPasswordButton.setMargin(new Insets(0, 0, 0, 0));
        forgotPasswordButton.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                forgotPasswordButton.getPreferredSize().height));
    }

    private JLabel buildSecurityFooter() {
        JLabel footer = new JLabel(
                "<html><div style='text-align:center'>"
                        + "Canal seguro · Autenticación RBAC<br>"
                        + "Pacientes · Médicos · Personal Administrativo · Administradores"
                        + "</div></html>");
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_MUTED);
        footer.setBorder(new EmptyBorder(12, 0, 0, 0));
        return footer;
    }

    private void bindEvents() {
        submitButton.addActionListener(event -> submit());
        togglePasswordButton.addActionListener(event -> togglePasswordVisibility());
        forgotPasswordButton.addActionListener(event -> showForgotPasswordInfo());

        KeyAdapter clearFeedbackOnType = new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent event) {
                hideFeedback();
            }
        };
        usernameField.addKeyListener(clearFeedbackOnType);
        passwordField.addKeyListener(clearFeedbackOnType);
    }

    private void submit() {
        hideFeedback();

        String username = usernameField.getText() == null
                ? ""
                : usernameField.getText().trim();
        char[] password = passwordField.getPassword();

        if (submitHandler == null) {
            Arrays.fill(password, '\0');
            showErrorMessage("La vista no está inicializada. Reinicie la aplicación.");
        } else {
            submitHandler.accept(username, password);
        }
    }

    private void togglePasswordVisibility() {
        boolean currentlyMasked = passwordField.getEchoChar() != 0;
        if (currentlyMasked) {
            passwordField.setEchoChar((char) 0);
            togglePasswordButton.setText("Ocultar");
        } else {
            passwordField.setEchoChar(defaultEchoChar);
            togglePasswordButton.setText("Mostrar");
        }
    }

    private void showForgotPasswordInfo() {
        JOptionPane.showMessageDialog(
                this,
                "El restablecimiento de contraseña se gestionará en el caso de uso CU-COM-05.\n"
                        + "Contacte con el servicio de soporte del hospital.",
                "Restablecer acceso",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void displayFeedback(String message,
                                 Color background,
                                 Color foreground,
                                 Color border,
                                 String icon) {
        feedbackPanel.setBackground(background);
        feedbackPanel.setBorder(new CompoundBorder(
                new LineBorder(border, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
        feedbackIcon.setForeground(foreground);
        feedbackIcon.setText(icon);
        feedbackText.setForeground(foreground);
        feedbackText.setText(message == null ? "" : message);
        feedbackPanel.setVisible(true);
        revalidate();
        repaint();
    }

    private void hideFeedback() {
        if (feedbackPanel.isVisible()) {
            feedbackPanel.setVisible(false);
            feedbackText.setText("");
            revalidate();
            repaint();
        }
    }

    private void configureAccessibility() {
        usernameField.getAccessibleContext().setAccessibleName("Usuario o identificador");
        usernameField.getAccessibleContext().setAccessibleDescription(
                "Introduzca su identificador de usuario del sistema hospitalario");
        passwordField.getAccessibleContext().setAccessibleName("Contraseña");
        passwordField.getAccessibleContext().setAccessibleDescription(
                "Introduzca su contraseña personal");
        submitButton.getAccessibleContext().setAccessibleName("Iniciar sesión");
        togglePasswordButton.getAccessibleContext().setAccessibleName(
                "Mostrar u ocultar la contraseña");
    }
}
