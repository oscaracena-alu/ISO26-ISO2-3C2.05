package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;

/**
 * Diálogo modal accesible para mostrar la ficha completa de un paciente (CU-ADM-10).
 */
public class PatientDetailDialog extends JDialog {

    public PatientDetailDialog(Window owner, PatientDetailModel patient) {
        super(owner, "Ficha de Paciente", ModalityType.APPLICATION_MODAL);
        setMinimumSize(new Dimension(560, 420));
        buildUi(patient);
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi(PatientDetailModel p) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CARD_BACKGROUND);

        // Cabecera
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.CARD_BACKGROUND);
        header.setBorder(BorderFactoryWrapper.headerBorder());
        JLabel title = new JLabel("Ficha de Paciente" + (p.id() != null ? " #" + p.id() : ""));
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT);
        header.add(title, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        // Cuerpo en cuadrícula 2 columnas
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(UiTheme.CARD_BACKGROUND);
        body.setBorder(new EmptyBorder(16, 20, 16, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.NORTHWEST;

        addField(body, gbc, 0, 0, "DNI", fallback(p.dni()));
        addField(body, gbc, 1, 0, "CÓDIGO SIP", fallback(p.sip()));
        addField(body, gbc, 0, 1, "NOMBRE COMPLETO",
                fallback(((p.firstName() != null ? p.firstName() : "") + " "
                        + (p.lastName() != null ? p.lastName() : "")).trim()));
        addField(body, gbc, 1, 1, "FECHA DE NACIMIENTO", fallback(p.birthDate()));
        addField(body, gbc, 0, 2, "GÉNERO", fallback(p.gender()));
        addField(body, gbc, 1, 2, "TELÉFONO", orUnavailable(p.phone()));
        addField(body, gbc, 0, 3, "CORREO ELECTRÓNICO", orUnavailable(p.email()));
        addField(body, gbc, 1, 3, "ESTADO", p.active() ? "Activo" : "Inactivo");

        gbc.gridwidth = 2;
        addField(body, gbc, 0, 4, "DIRECCIÓN", orUnavailable(p.address()));
        gbc.gridwidth = 1;

        addField(body, gbc, 0, 5, "FECHA DE ALTA", fallback(p.createdAt()));
        addField(body, gbc, 1, 5, "ÚLTIMA ACTUALIZACIÓN",
                p.updatedAt() != null && !p.updatedAt().isBlank() ? p.updatedAt() : "Sin modificaciones");

        root.add(body, BorderLayout.CENTER);

        // Pie con botón cerrar
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footer.setBackground(UiTheme.CARD_BACKGROUND);
        footer.setBorder(new MatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JButton closeBtn = RoundedButton.primary("Cerrar");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        root.registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(root);
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int col, int row, String labelText, String value) {
        gbc.gridx = col;
        gbc.gridy = row;

        JPanel cell = new JPanel(new BorderLayout(0, 2));
        cell.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.TEXT_MUTED);

        JLabel val = new JLabel("<html><body style='width:210px'>" + escapeHtml(value) + "</body></html>");
        val.setFont(UiTheme.FONT_BASE);
        val.setForeground(UiTheme.TEXT);

        cell.add(label, BorderLayout.NORTH);
        cell.add(val, BorderLayout.CENTER);
        panel.add(cell, gbc);
    }

    private String fallback(String value) {
        return value != null && !value.isBlank() ? value : "—";
    }

    private String orUnavailable(String value) {
        return value != null && !value.isBlank() ? value : "No disponible";
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class BorderFactoryWrapper {
        static javax.swing.border.Border headerBorder() {
            return new javax.swing.border.CompoundBorder(
                    new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                    new EmptyBorder(14, 20, 14, 20));
        }
    }
}
