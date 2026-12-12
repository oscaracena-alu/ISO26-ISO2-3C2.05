package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.controller.AppointmentAssignController;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentFormInput;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Vista Swing pasiva para CU-ADM-04. Captura la entrada y delega en el controlador.
 */
public class SwingAppointmentAssignView extends JFrame implements AppointmentAssignView {

    private static final int DEFAULT_SLOT_MINUTES = 15;
    private static final DateTimeFormatter PREVIEW_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JTextField prescriptionIdField = new JTextField(20);
    private final JTextField roomIdField = new JTextField(20);
    private final JTextField scheduledStartField = new JTextField(20);
    private final JTextArea notesArea = new JTextArea(4, 30);
    private final JLabel previewLabel = new JLabel(" ", SwingConstants.LEFT);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.LEFT);
    private final RoundedButton submitButton = RoundedButton.primary("Asignar cita");
    private AppointmentAssignController controller;

    public SwingAppointmentAssignView() {
        super("Asignar cita para prueba solicitada");
        buildUi();
    }

    public void setController(AppointmentAssignController controller) {
        this.controller = controller;
        refreshPreview();
    }

    public void render(Window owner) {
        setLocationRelativeTo(owner);
        setVisible(true);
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
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Prescripción ID"), c);
        c.gridx = 1;
        form.add(prescriptionIdField, c);

        c.gridx = 0;
        c.gridy++;
        form.add(new JLabel("Sala ID"), c);
        c.gridx = 1;
        form.add(roomIdField, c);

        c.gridx = 0;
        c.gridy++;
        form.add(new JLabel("Inicio (AAAA-MM-DDTHH:mm:ss)"), c);
        c.gridx = 1;
        form.add(scheduledStartField, c);

        c.gridx = 1;
        c.gridy++;
        previewLabel.setForeground(UiTheme.TEXT_MUTED);
        previewLabel.setFont(UiTheme.FONT_SMALL);
        form.add(previewLabel, c);

        c.gridx = 0;
        c.gridy++;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Notas"), c);
        c.gridx = 1;
        form.add(new JScrollPane(notesArea), c);

        c.gridx = 1;
        c.gridy++;
        c.anchor = GridBagConstraints.EAST;
        form.add(submitButton, c);

        statusLabel.setForeground(UiTheme.TEXT);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));

        add(form, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> {
            if (controller != null) {
                controller.assignAppointment(getFormInput());
            }
        });
        scheduledStartField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshPreview();
            }
        });

        pack();
        setLocationRelativeTo(null);
    }

    public AppointmentFormInput getFormInput() {
        return new AppointmentFormInput(
                prescriptionIdField.getText(),
                roomIdField.getText(),
                scheduledStartField.getText(),
                notesArea.getText());
    }

    private void refreshPreview() {
        if (controller == null) {
            return;
        }
        controller.estimateScheduledEnd(scheduledStartField.getText(), DEFAULT_SLOT_MINUTES)
                .ifPresentOrElse(
                        end -> previewLabel.setText("Fin previsto orientativo (15 min): "
                                + PREVIEW_FORMATTER.format(end)),
                        () -> previewLabel.setText(" "));
    }

    @Override
    public void setLoading(boolean state) {
        submitButton.setEnabled(!state);
        statusLabel.setForeground(UiTheme.TEXT);
        statusLabel.setText(state ? "Asignando cita..." : " ");
    }

    @Override
    public void showValidationError(String message) {
        statusLabel.setForeground(UiTheme.ERROR_TEXT);
        statusLabel.setText(message);
    }

    @Override
    public void showSuccess(AppointmentResponseDTO response) {
        String room = response.roomId() != null ? " Sala: " + response.roomId() + "." : "";
        String end = response.scheduledEnd().isBlank()
                ? ""
                : " Fin previsto: " + response.scheduledEnd() + ".";
        statusLabel.setForeground(UiTheme.SUCCESS_TEXT);
        statusLabel.setText("Cita " + response.id() + " asignada correctamente." + room + end);
    }

    @Override
    public void showError(String message) {
        statusLabel.setForeground(UiTheme.ERROR_TEXT);
        statusLabel.setText(message);
    }
}
