package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.PrescriptionController;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Vista Swing pasiva para CU-MED-01. Captura entrada y delega al controlador.
 */
public class SwingPrescriptionView extends JFrame implements PrescriptionView {

    private final PrescriptionController controller;
    private final JTextField patientIdField = new JTextField(20);
    private final JTextField testTypeIdField = new JTextField(20);
    private final JComboBox<String> priorityCombo = new JComboBox<>(new String[]{"NORMAL", "PREFERENT", "URGENT"});
    private final JTextArea clinicalDataArea = new JTextArea(4, 30);
    private final JTextArea medicalJustificationArea = new JTextArea(4, 30);
    private final JTextArea observationsArea = new JTextArea(3, 30);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.LEFT);
    private final RoundedButton submitButton = RoundedButton.primary("Solicitar prueba");

    public SwingPrescriptionView(PrescriptionController controller) {
        super("Solicitar prueba diagnóstica");
        this.controller = controller;
        buildUi();
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.setBackground(UiTheme.BACKGROUND);

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0;
        form.add(new JLabel("Paciente ID"), c);
        c.gridx = 1;
        form.add(patientIdField, c);

        c.gridx = 0; c.gridy++;
        form.add(new JLabel("Tipo de prueba ID"), c);
        c.gridx = 1;
        form.add(testTypeIdField, c);

        c.gridx = 0; c.gridy++;
        form.add(new JLabel("Prioridad"), c);
        c.gridx = 1;
        form.add(priorityCombo, c);

        c.gridx = 0; c.gridy++;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Datos clínicos"), c);
        c.gridx = 1;
        form.add(new JScrollPane(clinicalDataArea), c);

        c.gridx = 0; c.gridy++;
        form.add(new JLabel("Justificación médica"), c);
        c.gridx = 1;
        form.add(new JScrollPane(medicalJustificationArea), c);

        c.gridx = 0; c.gridy++;
        form.add(new JLabel("Observaciones"), c);
        c.gridx = 1;
        form.add(new JScrollPane(observationsArea), c);

        c.gridx = 1; c.gridy++;
        c.anchor = GridBagConstraints.EAST;
        form.add(submitButton, c);

        statusLabel.setForeground(UiTheme.TEXT);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));

        add(form, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> controller.submitPrescription(getFormInput()));
        pack();
        setLocationRelativeTo(null);
    }

    public void render() {
        setVisible(true);
    }

    public PrescriptionFormInput getFormInput() {
        Object selected = priorityCombo.getSelectedItem();
        return new PrescriptionFormInput(
                patientIdField.getText(),
                testTypeIdField.getText(),
                selected == null ? null : selected.toString(),
                clinicalDataArea.getText(),
                medicalJustificationArea.getText(),
                observationsArea.getText());
    }

    @Override
    public void setLoading(boolean state) {
        submitButton.setEnabled(!state);
        statusLabel.setForeground(UiTheme.TEXT);
        statusLabel.setText(state ? "Enviando prescripción..." : " ");
    }

    @Override
    public void showValidationError(String message) {
        statusLabel.setForeground(UiTheme.ERROR_TEXT);
        statusLabel.setText(message);
    }

    @Override
    public void showSuccess(PrescriptionResponseDTO response) {
        statusLabel.setForeground(UiTheme.SUCCESS_TEXT);
        statusLabel.setText("Prescripción creada. ID: " + response.id() + " Estado: " + response.status());
    }

    @Override
    public void showError(String message) {
        statusLabel.setForeground(UiTheme.ERROR_TEXT);
        statusLabel.setText(message);
    }
}
