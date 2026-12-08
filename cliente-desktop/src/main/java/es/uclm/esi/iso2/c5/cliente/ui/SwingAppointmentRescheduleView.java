package es.uclm.esi.iso2.c5.cliente.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import es.uclm.esi.iso2.c5.cliente.controller.AppointmentRescheduleController;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

public class SwingAppointmentRescheduleView extends JFrame implements AppointmentRescheduleView {

    private static final Color BG_SURFACE = Color.WHITE;
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color TEXT_ERROR = new Color(220, 38, 38);
    private static final Color TEXT_SUCCESS = new Color(22, 163, 74);

    private final JTextField appointmentIdField = new JTextField(12);
    private final JTextField newRoomIdField = new JTextField(12);
    private final JTextField newScheduledStartField = new JTextField(22);
    private final JTextArea reasonArea = new JTextArea(4, 28);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton submitButton;
    private final JButton cancelButton;

    private Consumer<AppointmentRescheduleController.RescheduleFormInput> onSubmit;
    private Runnable onCancel;

    public SwingAppointmentRescheduleView() {
        super("Reprogramar cita diagnóstica");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        getContentPane().setBackground(BG_SURFACE);

        this.submitButton = RoundedButton.primary("Guardar reprogramación");
        this.cancelButton = RoundedButton.secondary("Cancelar");

        initComponents();
        pack();
        setLocationRelativeTo(null);
    }

    public void setOnSubmit(Consumer<AppointmentRescheduleController.RescheduleFormInput> onSubmit) {
        this.onSubmit = onSubmit;
    }

    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    public void prefill(Long appointmentId, Long currentRoomId, String suggestedIsoStart) {
        if (appointmentId != null) {
            appointmentIdField.setText(String.valueOf(appointmentId));
        }
        if (currentRoomId != null) {
            newRoomIdField.setText(String.valueOf(currentRoomId));
        }
        if (suggestedIsoStart != null) {
            newScheduledStartField.setText(suggestedIsoStart);
        }
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG_SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(BG_SURFACE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("ID de cita:"), gbc);
        gbc.gridx = 1;
        form.add(appointmentIdField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Nueva sala (ID):"), gbc);
        gbc.gridx = 1;
        form.add(newRoomIdField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Nueva fecha/hora (ISO):"), gbc);
        gbc.gridx = 1;
        form.add(newScheduledStartField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Motivo:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.BOTH;
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);
        form.add(new JScrollPane(reasonArea), gbc);

        statusLabel.setForeground(TEXT_MUTED);
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(statusLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setBackground(BG_SURFACE);
        actions.add(cancelButton);
        actions.add(submitButton);

        submitButton.addActionListener(e -> {
            if (onSubmit != null) {
                onSubmit.accept(new AppointmentRescheduleController.RescheduleFormInput(
                        appointmentIdField.getText(),
                        newRoomIdField.getText(),
                        newScheduledStartField.getText(),
                        reasonArea.getText()
                ));
            }
        });

        cancelButton.addActionListener(e -> {
            if (onCancel != null) {
                onCancel.run();
            } else {
                dispose();
            }
        });

        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    @Override
    public void setLoading(boolean loading) {
        submitButton.setEnabled(!loading);
        cancelButton.setEnabled(!loading);
        statusLabel.setForeground(TEXT_MUTED);
        statusLabel.setText(loading ? "Reprogramando cita..." : " ");
    }

    @Override
    public void showValidationError(String message) {
        statusLabel.setForeground(TEXT_ERROR);
        statusLabel.setText(Objects.toString(message, "Datos no válidos"));
    }

    @Override
    public void showError(String message) {
        statusLabel.setForeground(TEXT_ERROR);
        String msg = Objects.toString(message, "Error al reprogramar la cita");
        statusLabel.setText(msg);
        JOptionPane.showMessageDialog(this, msg, "Error de reprogramación", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void showSuccess(AppointmentResponseDTO updatedAppointment) {
        statusLabel.setForeground(TEXT_SUCCESS);
        statusLabel.setText("Cita #" + updatedAppointment.id() + " reprogramada (" + updatedAppointment.status() + ")");
    }
}