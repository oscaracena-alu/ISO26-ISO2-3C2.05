package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.Gender;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Diálogo Swing de alta de pacientes (CU-ADM-01), implementación de la frontera
 * {@code PatientRegistrationDialog} del diagrama de clases de diseño.
 *
 * Sigue el boceto del caso de uso: datos de identificación, datos personales y
 * de contacto, botones «Registrar paciente» y «Limpiar», errores en línea bajo
 * cada campo y un aviso general para duplicados, errores de servidor y éxito.
 * No contiene lógica de negocio: entrega el formulario al controlador mediante
 * {@link #onSubmit(Consumer)} y se actualiza con {@link #showErrors(Map)},
 * {@link #showDuplicateWarning(String)} y {@link #showSuccess()}.
 */
public class PatientRegistrationDialog extends JDialog implements PatientRegistrationView {

    private static final String GENDER_PLACEHOLDER = "Seleccione género";
    private static final String SUBMIT_TEXT = "Registrar paciente";
    private static final String SUBMIT_LOADING_TEXT = "Registrando...";
    private static final int CONTROL_HEIGHT = 36;
    private static final int CONTROL_WIDTH = 230;
    private static final String NO_ERROR_TEXT = " ";

    private final Map<String, JComponent> inputs = new LinkedHashMap<>();
    private final Map<String, JLabel> errorLabels = new LinkedHashMap<>();
    private final Set<String> invalidFields = new HashSet<>();

    private final JTextField dniField = new JTextField();
    private final JTextField sipField = new JTextField();
    private final JTextField firstNameField = new JTextField();
    private final JTextField lastNameField = new JTextField();
    private final JTextField birthDateField = new JTextField();
    private final JComboBox<String> genderCombo = new JComboBox<>();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField addressField = new JTextField();

    private final JButton submitButton = RoundedButton.primary(SUBMIT_TEXT);
    private final JButton clearButton = RoundedButton.secondary("Limpiar");

    private final JPanel feedbackPanel = new JPanel(new BorderLayout());
    private final JTextArea feedbackText = new JTextArea();
    private final Border defaultComboBorder = genderCombo.getBorder();

    private Consumer<CreatePatientRequest> submitHandler;

    public PatientRegistrationDialog(Window owner) {
        super(owner, "Alta de paciente - Servicio de Radiodiagnóstico",
                Dialog.ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configureGenderCombo();
        setContentPane(buildContent());
        getRootPane().setDefaultButton(submitButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setMinimumSize(new Dimension(560, 520));
        setSize(640, 700);
        setLocationRelativeTo(owner);
    }

    // ------------------------------------------------------------------
    // Contrato PatientRegistrationView
    // ------------------------------------------------------------------

    @Override
    public void render() {
        SwingUtilities.invokeLater(dniField::requestFocusInWindow);
    }

    @Override
    public void onSubmit(Consumer<CreatePatientRequest> handler) {
        this.submitHandler = handler;
    }

    @Override
    public void showErrors(Map<String, String> errors) {
        hideFeedback();
        clearFieldErrors();

        List<String> generalMessages = new ArrayList<>();
        errors.forEach((field, message) -> {
            if (errorLabels.containsKey(field)) {
                markInvalid(field, message);
            } else {
                generalMessages.add(message);
            }
        });

        if (!generalMessages.isEmpty()) {
            displayFeedback(String.join(" ", generalMessages),
                    UiTheme.ERROR_BG, UiTheme.ERROR_TEXT, UiTheme.ERROR_BORDER);
        }
        focusFirstInvalidField();
    }

    @Override
    public void showDuplicateWarning(String message) {
        clearFieldErrors();
        displayFeedback(message,
                UiTheme.WARNING_BG, UiTheme.WARNING_TEXT, UiTheme.WARNING_BORDER);
        dniField.requestFocusInWindow();
    }

    @Override
    public void showSuccess() {
        resetForm();
        displayFeedback("Paciente registrado correctamente.",
                UiTheme.SUCCESS_BG, UiTheme.SUCCESS_TEXT, UiTheme.SUCCESS_BORDER);
        dniField.requestFocusInWindow();
    }

    @Override
    public void setLoading(boolean loading) {
        inputs.values().forEach(input -> input.setEnabled(!loading));
        submitButton.setEnabled(!loading);
        clearButton.setEnabled(!loading);
        submitButton.setText(loading ? SUBMIT_LOADING_TEXT : SUBMIT_TEXT);
        setCursor(loading
                ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
                : Cursor.getDefaultCursor());
    }

    // ------------------------------------------------------------------
    // Construcción de la interfaz
    // ------------------------------------------------------------------

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildFormArea(), BorderLayout.CENTER);
        root.add(buildActions(), BorderLayout.SOUTH);
        return root;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(16, 24, 16, 24)));

        JLabel title = new JLabel("Alta de paciente");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Introduzca los datos del nuevo paciente. Los campos con * son obligatorios.");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        return header;
    }

    private JComponent buildFormArea() {
        ScrollableForm form = new ScrollableForm();
        form.setLayout(new GridBagLayout());
        form.setBackground(UiTheme.BACKGROUND);
        form.setBorder(new EmptyBorder(16, 24, 8, 24));

        buildFeedbackPanel();
        addFullRow(form, 0, feedbackPanel);

        addRow(form, 1,
                fieldBlock(CreatePatientRequest.FIELD_DNI, "DNI *", dniField),
                fieldBlock(CreatePatientRequest.FIELD_SIP, "SIP *", sipField));
        addRow(form, 2,
                fieldBlock(CreatePatientRequest.FIELD_FIRST_NAME, "Nombre *", firstNameField),
                fieldBlock(CreatePatientRequest.FIELD_LAST_NAME, "Apellidos *", lastNameField));
        addRow(form, 3,
                fieldBlock(CreatePatientRequest.FIELD_BIRTH_DATE,
                        "Fecha de nacimiento * (AAAA-MM-DD)", birthDateField),
                fieldBlock(CreatePatientRequest.FIELD_GENDER, "Género *", genderCombo));
        addRow(form, 4,
                fieldBlock(CreatePatientRequest.FIELD_PHONE, "Teléfono", phoneField),
                fieldBlock(CreatePatientRequest.FIELD_EMAIL, "Correo electrónico", emailField));
        addFullRow(form, 5,
                fieldBlock(CreatePatientRequest.FIELD_ADDRESS, "Dirección", addressField));

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 6;
        filler.gridwidth = 2;
        filler.weighty = 1;
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        form.add(spacer, filler);

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JComponent buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setBackground(UiTheme.BACKGROUND);
        actions.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(12, 24, 12, 24)));

        clearButton.setPreferredSize(new Dimension(120, 40));
        submitButton.setPreferredSize(new Dimension(180, 40));
        clearButton.addActionListener(event -> clearForm());
        submitButton.addActionListener(event -> handleSubmit());

        actions.add(clearButton);
        actions.add(submitButton);
        return actions;
    }

    private void buildFeedbackPanel() {
        feedbackText.setEditable(false);
        feedbackText.setFocusable(false);
        feedbackText.setOpaque(false);
        feedbackText.setLineWrap(true);
        feedbackText.setWrapStyleWord(true);
        feedbackText.setFont(UiTheme.FONT_BASE);

        feedbackPanel.add(feedbackText, BorderLayout.CENTER);
        feedbackPanel.setVisible(false);
    }

    private void configureGenderCombo() {
        genderCombo.addItem(GENDER_PLACEHOLDER);
        for (Gender gender : Gender.values()) {
            genderCombo.addItem(gender.label());
        }
        genderCombo.setFont(UiTheme.FONT_BASE);
        genderCombo.setBackground(Color.WHITE);
        genderCombo.addItemListener(event -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                clearFieldError(CreatePatientRequest.FIELD_GENDER);
            }
        });
    }

    /**
     * Bloque de un campo: etiqueta, control y espacio reservado para el error
     * en línea (así el formulario no «salta» al mostrar u ocultar errores).
     */
    private JComponent fieldBlock(String key, String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_LABEL);
        label.setForeground(UiTheme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setPreferredSize(new Dimension(CONTROL_WIDTH, CONTROL_HEIGHT));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, CONTROL_HEIGHT));
        if (input instanceof JTextField textField) {
            styleTextField(key, textField);
        }

        JLabel error = new JLabel(NO_ERROR_TEXT);
        error.setFont(UiTheme.FONT_SMALL);
        error.setForeground(UiTheme.ERROR_TEXT);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        int errorHeight = error.getPreferredSize().height;
        error.setPreferredSize(new Dimension(CONTROL_WIDTH, errorHeight));
        error.setMinimumSize(new Dimension(0, errorHeight));
        error.setMaximumSize(new Dimension(Integer.MAX_VALUE, errorHeight));

        inputs.put(key, input);
        errorLabels.put(key, error);

        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.add(label);
        block.add(Box.createVerticalStrut(4));
        block.add(input);
        block.add(error);
        int blockHeight = block.getPreferredSize().height;
        block.setPreferredSize(new Dimension(CONTROL_WIDTH, blockHeight));
        block.setMinimumSize(new Dimension(0, blockHeight));
        return block;
    }

    private void styleTextField(String key, JTextField field) {
        field.setFont(UiTheme.FONT_BASE);
        field.setForeground(UiTheme.TEXT);
        field.setBorder(fieldBorder(UiTheme.BORDER, 1));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                refreshBorder(key);
            }

            @Override
            public void focusLost(FocusEvent event) {
                refreshBorder(key);
            }
        });
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent event) {
                clearFieldError(key);
            }
        });
    }

    private static Border fieldBorder(Color color, int thickness) {
        return new CompoundBorder(
                new LineBorder(color, thickness, true),
                new EmptyBorder(0, 10, 0, 10));
    }

    private static void addRow(JPanel form, int row, JComponent left, JComponent right) {
        GridBagConstraints leftConstraints = baseConstraints(row);
        leftConstraints.gridx = 0;
        leftConstraints.insets = new Insets(0, 0, 4, 8);
        form.add(left, leftConstraints);

        GridBagConstraints rightConstraints = baseConstraints(row);
        rightConstraints.gridx = 1;
        rightConstraints.insets = new Insets(0, 8, 4, 0);
        form.add(right, rightConstraints);
    }

    private static void addFullRow(JPanel form, int row, JComponent component) {
        GridBagConstraints constraints = baseConstraints(row);
        constraints.gridx = 0;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(0, 0, 4, 0);
        form.add(component, constraints);
    }

    private static GridBagConstraints baseConstraints(int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.weightx = 0.5;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        return constraints;
    }

    // ------------------------------------------------------------------
    // Comportamiento
    // ------------------------------------------------------------------

    private void handleSubmit() {
        hideFeedback();
        clearFieldErrors();

        if (submitHandler != null) {
            submitHandler.accept(readForm());
        }
    }

    private CreatePatientRequest readForm() {
        int selected = genderCombo.getSelectedIndex();
        String genderCode = selected > 0 ? Gender.values()[selected - 1].code() : null;

        return new CreatePatientRequest(
                dniField.getText(),
                sipField.getText(),
                firstNameField.getText(),
                lastNameField.getText(),
                birthDateField.getText(),
                genderCode,
                phoneField.getText(),
                emailField.getText(),
                addressField.getText());
    }

    /** Acción del botón «Limpiar»: vacía el formulario sin llamar al controlador. */
    private void clearForm() {
        resetForm();
        hideFeedback();
        dniField.requestFocusInWindow();
    }

    private void resetForm() {
        List.of(dniField, sipField, firstNameField, lastNameField, birthDateField,
                phoneField, emailField, addressField).forEach(field -> field.setText(""));
        genderCombo.setSelectedIndex(0);
        clearFieldErrors();
    }

    private void markInvalid(String key, String message) {
        JLabel label = errorLabels.get(key);
        label.setText(message);
        label.setToolTipText(message);
        invalidFields.add(key);
        refreshBorder(key);
    }

    private void clearFieldError(String key) {
        if (invalidFields.remove(key)) {
            JLabel label = errorLabels.get(key);
            label.setText(NO_ERROR_TEXT);
            label.setToolTipText(null);
            refreshBorder(key);
        }
    }

    private void clearFieldErrors() {
        new ArrayList<>(invalidFields).forEach(this::clearFieldError);
    }

    private void refreshBorder(String key) {
        JComponent input = inputs.get(key);
        boolean invalid = invalidFields.contains(key);

        if (input instanceof JTextField field) {
            boolean focused = field.hasFocus();
            Color color = invalid
                    ? UiTheme.ERROR_TEXT
                    : (focused ? UiTheme.PRIMARY : UiTheme.BORDER);
            field.setBorder(fieldBorder(color, focused || invalid ? 2 : 1));
        } else if (input == genderCombo) {
            genderCombo.setBorder(invalid
                    ? BorderFactory.createLineBorder(UiTheme.ERROR_TEXT, 2)
                    : defaultComboBorder);
        }
    }

    private void focusFirstInvalidField() {
        inputs.entrySet().stream()
                .filter(entry -> invalidFields.contains(entry.getKey()))
                .findFirst()
                .ifPresent(entry -> entry.getValue().requestFocusInWindow());
    }

    private void displayFeedback(String message, Color background, Color foreground, Color border) {
        feedbackText.setText(message);
        feedbackText.setForeground(foreground);
        feedbackPanel.setBackground(background);
        feedbackPanel.setOpaque(true);
        feedbackPanel.setBorder(new CompoundBorder(
                new LineBorder(border, 1, true),
                new EmptyBorder(10, 12, 10, 12)));
        feedbackPanel.setVisible(true);
        feedbackPanel.revalidate();
        feedbackPanel.repaint();
    }

    private void hideFeedback() {
        feedbackPanel.setVisible(false);
        feedbackText.setText("");
        feedbackPanel.revalidate();
    }

    /**
     * Panel que adapta su ancho al viewport del {@link JScrollPane} y permite el
     * desplazamiento vertical cuando el formulario no cabe en la ventana.
     */
    private static final class ScrollableForm extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 32, 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
