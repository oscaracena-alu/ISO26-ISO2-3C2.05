package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.UserRole;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Vista principal posterior al login.
 *
 * El contenido se selecciona a partir del rol devuelto por el servidor
 * (PATIENT, DOCTOR, ADMISSION, ADMIN). Se trata de un esqueleto de navegación
 * para CU-COM-01: cada tarjeta representa un módulo que se implementará en su
 * caso de uso correspondiente.
 *
 * Cuando un caso de uso ya está implementado se registra una
 * {@link ModuleAction} asociada al título del módulo (por ejemplo,
 * CU-ADM-01 sobre "Maestro de pacientes"); la tarjeta sustituye entonces el
 * texto "Próximamente" por un botón que abre esa funcionalidad.
 */
public class MainFrame extends JFrame {

    /**
     * Acción que una tarjeta de módulo puede lanzar.
     *
     * @param label   texto del botón de la tarjeta
     * @param onClick acción a ejecutar; recibe la ventana principal como propietaria
     */
    public record ModuleAction(String label, Consumer<Window> onClick) {

        public ModuleAction {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(onClick, "onClick");
        }
    }

    private static final DateTimeFormatter EXPIRATION_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SessionToken session;
    private final Runnable onLogout;
    private final Map<String, ModuleAction> moduleActions;

    public MainFrame(SessionToken session, Runnable onLogout) {
        this(session, onLogout, Map.of());
    }

    /**
     * @param moduleActions acciones disponibles, indexadas por el título del módulo
     *                      ({@link UserRole.Module#title()}) al que pertenecen
     */
    public MainFrame(SessionToken session, Runnable onLogout, Map<String, ModuleAction> moduleActions) {
        super("Servicio de Radiodiagnóstico - " + session.userRole().displayName());
        this.session = Objects.requireNonNull(session, "session");
        this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
        this.moduleActions = Map.copyOf(Objects.requireNonNull(moduleActions, "moduleActions"));

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setSize(1040, 700);
        setLocationRelativeTo(null);
        setContentPane(buildContent());
    }

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        return root;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(14, 24, 14, 24)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(new HospitalIcon(38)));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hospital General");
        title.setFont(UiTheme.FONT_BOLD.deriveFont(17f));
        title.setForeground(UiTheme.TEXT);
        JLabel subtitle = new JLabel("Servicio de Radiodiagnóstico");
        subtitle.setFont(UiTheme.FONT_SMALL);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        brandText.add(title);
        brandText.add(subtitle);
        brand.add(brandText);
        header.add(brand, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel userName = new JLabel(displayName());
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(14f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel(session.userRole().displayName() + " · " + session.role());
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);
        userText.add(roleLabel);
        right.add(userText);

        JButton logoutButton = RoundedButton.secondary("Cerrar sesión");
        logoutButton.setPreferredSize(new Dimension(130, 36));
        logoutButton.setMaximumSize(new Dimension(130, 36));
        logoutButton.addActionListener(event -> logout());
        right.add(logoutButton);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    private JComponent buildBody() {
        JPanel body = new ScrollablePanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(24, 32, 28, 32));

        body.add(buildWelcomeCard());
        body.add(Box.createVerticalStrut(24));

        JLabel section = new JLabel("Módulos disponibles para " + session.userRole().displayName());
        section.setFont(UiTheme.FONT_SECTION);
        section.setForeground(UiTheme.TEXT);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(section);
        body.add(Box.createVerticalStrut(12));
        body.add(buildModulesPanel());
        body.add(Box.createVerticalStrut(16));

        JLabel note = new JLabel(
                "<html>Este panel es el esqueleto de navegación de CU-COM-01. "
                        + "Los módulos se habilitarán en sus casos de uso correspondientes.</html>");
        note.setFont(UiTheme.FONT_SMALL);
        note.setForeground(UiTheme.TEXT_MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(note);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JComponent buildWelcomeCard() {
        UserRole role = session.userRole();

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(24, 24, 24, 24)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Bienvenido/a, " + displayName());
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Ha iniciado sesión como " + role.displayName() + " (" + session.role() + ")");
        subtitle.setFont(UiTheme.FONT_SUBTITLE);
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        texts.add(title);
        texts.add(Box.createVerticalStrut(4));
        texts.add(subtitle);
        card.add(texts, BorderLayout.NORTH);

        JTextArea description = createTextArea(role.description(), UiTheme.FONT_BASE, UiTheme.TEXT);
        description.setRows(2);
        card.add(description, BorderLayout.CENTER);

        JPanel sessionInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sessionInfo.setOpaque(false);

        boolean unknownRole = role == UserRole.UNKNOWN;
        JLabel status = new JLabel(unknownRole ? "Rol no reconocido" : "Sesión activa");
        status.setOpaque(true);
        status.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD));
        status.setBackground(unknownRole ? UiTheme.WARNING_BG : UiTheme.SUCCESS_BG);
        status.setForeground(unknownRole ? UiTheme.WARNING_TEXT : UiTheme.SUCCESS_TEXT);
        status.setBorder(new CompoundBorder(
                new LineBorder(unknownRole ? UiTheme.WARNING_BORDER : UiTheme.SUCCESS_BORDER, 1, true),
                new EmptyBorder(4, 8, 4, 8)));

        JLabel expiration = new JLabel(
                "Token JWT protegido · Válido hasta: " + formatExpiration());
        expiration.setFont(UiTheme.FONT_SMALL);
        expiration.setForeground(UiTheme.TEXT_MUTED);

        sessionInfo.add(status);
        sessionInfo.add(expiration);
        card.add(sessionInfo, BorderLayout.SOUTH);

        return card;
    }

    private JComponent buildModulesPanel() {
        List<UserRole.Module> modules = session.userRole().modules();

        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (UserRole.Module module : modules) {
            grid.add(buildModuleCard(module));
        }
        return grid;
    }

    private JComponent buildModuleCard(UserRole.Module module) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(16, 16, 16, 16)));

        JLabel title = new JLabel(module.title());
        title.setFont(UiTheme.FONT_BOLD.deriveFont(15f));
        title.setForeground(UiTheme.TEXT);

        JTextArea description = createTextArea(
                module.description(), UiTheme.FONT_SMALL, UiTheme.TEXT_MUTED);
        description.setRows(2);

        card.add(title, BorderLayout.NORTH);
        card.add(description, BorderLayout.CENTER);
        card.add(buildModuleFooter(module), BorderLayout.SOUTH);
        return card;
    }

    /**
     * Pie de la tarjeta: botón de acción si el módulo ya está implementado o el
     * texto "Próximamente" en caso contrario.
     */
    private JComponent buildModuleFooter(UserRole.Module module) {
        ModuleAction action = moduleActions.get(module.title());
        JComponent footer;

        if (action == null) {
            JLabel soon = new JLabel("Próximamente");
            soon.setFont(UiTheme.FONT_SMALL);
            soon.setForeground(UiTheme.TEXT_MUTED);
            footer = soon;
        } else {
            JButton actionButton = RoundedButton.primary(action.label());
            actionButton.setPreferredSize(new Dimension(190, 36));
            actionButton.addActionListener(event -> action.onClick().accept(this));

            JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            holder.setOpaque(false);
            holder.add(actionButton);
            footer = holder;
        }

        return footer;
    }

    private JComponent buildFooter() {
        JLabel footer = new JLabel(
                "Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica · SESCAM");
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_MUTED);
        footer.setBorder(new EmptyBorder(8, 16, 12, 16));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BACKGROUND);
        panel.add(footer, BorderLayout.CENTER);
        return panel;
    }

    private void logout() {
        int option = JOptionPane.showConfirmDialog(
                this,
                "¿Desea cerrar la sesión actual?",
                "Cerrar sesión",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (option == JOptionPane.YES_OPTION) {
            dispose();
            onLogout.run();
        }
    }

    private String displayName() {
        return session.name() == null || session.name().isBlank()
                ? "Usuario"
                : session.name();
    }

    private String formatExpiration() {
        Instant expiresAt = session.expiresAtInstant();
        String formatted;

        if (expiresAt == null) {
            formatted = "No especificada";
        } else {
            formatted = EXPIRATION_FORMATTER
                    .withZone(ZoneId.systemDefault())
                    .format(expiresAt);
        }

        return formatted;
    }

    private static JTextArea createTextArea(String text, Font font, Color color) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font);
        area.setForeground(color);
        area.setBorder(BorderFactory.createEmptyBorder());
        return area;
    }

    /**
     * Panel que adapta su ancho al viewport del {@link JScrollPane} y mantiene
     * el desplazamiento vertical cuando el contenido excede la ventana.
     */
    private static final class ScrollablePanel extends JPanel implements Scrollable {

        private ScrollablePanel() {
            super();
        }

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
