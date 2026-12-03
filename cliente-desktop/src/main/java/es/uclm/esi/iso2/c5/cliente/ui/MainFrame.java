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
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Vista principal (Home / Dashboard) posterior al login.
 *
 * El contenido se selecciona a partir del rol devuelto por el servidor
 * (PATIENT, DOCTOR, ADMISSION, ADMIN). Cada tarjeta representa un módulo que
 * se implementa en su caso de uso correspondiente.
 *
 * Cuando un caso de uso ya está implementado se registra una
 * {@link ModuleAction} asociada al título del módulo (por ejemplo,
 * CU-ADM-01 sobre "Maestro de pacientes"); la tarjeta sustituye entonces el
 * texto "Próximamente" por un botón que abre esa funcionalidad.
 *
 * Réplica idéntica de la versión web (screenshots/web/admin-home.png):
 * - Cabecera homogénea con logo del hospital y botón «Cerrar sesión» celeste.
 * - Tarjeta de bienvenida con estado de sesión activa y token JWT.
 * - Grid de módulos en 2 columnas con iconos Material Symbols, indicador azul en el módulo activo «Roles y permisos» y enlace «Disponible».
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
    private final Consumer<SessionToken> onOpenRoles;
    private final Map<String, ModuleAction> moduleActions;

    public MainFrame(SessionToken session, Runnable onLogout) {
        this(session, onLogout, null, Map.of());
    }

    public MainFrame(SessionToken session, Runnable onLogout, Consumer<SessionToken> onOpenRoles) {
        this(session, onLogout, onOpenRoles, Map.of());
    }

    public MainFrame(SessionToken session, Runnable onLogout, Map<String, ModuleAction> moduleActions) {
        this(session, onLogout, null, moduleActions);
    }

    /**
     * @param onOpenRoles   acción que abre la gestión de roles (puede ser {@code null})
     * @param moduleActions acciones disponibles, indexadas por el título del módulo
     *                      ({@link UserRole.Module#title()}) al que pertenecen
     */
    public MainFrame(SessionToken session,
                     Runnable onLogout,
                     Consumer<SessionToken> onOpenRoles,
                     Map<String, ModuleAction> moduleActions) {
        super("Servicio de Radiodiagnóstico - " + session.userRole().displayName());
        this.session = Objects.requireNonNull(session, "session");
        this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
        this.onOpenRoles = onOpenRoles;
        this.moduleActions = Map.copyOf(Objects.requireNonNull(moduleActions, "moduleActions"));

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 600));
        setContentPane(buildContent());
        getContentPane().setPreferredSize(new Dimension(1280, 720));
        pack();
        setLocationRelativeTo(null);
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
                new MatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                new EmptyBorder(14, 32, 14, 32)));

        // IZQUIERDA: Badge del logo del hospital + Título y Subtítulo
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        JPanel brandBadge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0xE0F2FE));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.setColor(new Color(0xBAE6FD));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                } finally {
                    g2.dispose();
                }
            }
        };
        brandBadge.setOpaque(false);
        brandBadge.setPreferredSize(new Dimension(38, 38));
        brandBadge.add(new JLabel(new MaterialIcon("local_hospital", 22, UiTheme.PRIMARY)));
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

        // DERECHA: Perfil del usuario + Botón «Cerrar sesión» (idéntico a la web)
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        JLabel userName = new JLabel(displayName());
        userName.setFont(UiTheme.FONT_BOLD.deriveFont(13.5f));
        userName.setForeground(UiTheme.TEXT);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel roleLabel = new JLabel(session.userRole().displayName() + " · " + session.role());
        roleLabel.setFont(UiTheme.FONT_SMALL);
        roleLabel.setForeground(UiTheme.TEXT_MUTED);
        roleLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        userText.add(userName);
        userText.add(roleLabel);
        right.add(userText);

        JButton logoutButton = RoundedButton.lightBlue("Cerrar sesión",
                new MaterialIcon("logout", 16, UiTheme.PRIMARY));
        logoutButton.setPreferredSize(new Dimension(145, 36));
        logoutButton.addActionListener(event -> logout());
        right.add(logoutButton);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    private JComponent buildBody() {
        JPanel body = new ScrollablePanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiTheme.BACKGROUND);
        body.setBorder(new EmptyBorder(22, 32, 18, 32));

        body.add(buildWelcomeCard());
        body.add(Box.createVerticalStrut(20));

        JLabel section = new JLabel("Módulos disponibles para " + session.userRole().displayName());
        section.setFont(UiTheme.FONT_SECTION.deriveFont(16f));
        section.setForeground(UiTheme.TEXT);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(section);
        body.add(Box.createVerticalStrut(12));
        body.add(buildModulesPanel());
        body.add(Box.createVerticalStrut(16));

        JLabel note = new JLabel(
                "Este panel es el esqueleto de navegación de CU-COM-01. "
                        + "Los módulos se habilitarán en sus casos de uso correspondientes.");
        note.setFont(UiTheme.FONT_SMALL);
        note.setForeground(UiTheme.TEXT_MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(note);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JComponent buildWelcomeCard() {
        UserRole role = session.userRole();

        JPanel card = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(new Color(0xE2E8F0));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                } finally {
                    g2.dispose();
                }
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(22, 26, 18, 26));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Bienvenido/a, " + displayName());
        title.setFont(UiTheme.FONT_TITLE.deriveFont(21f));
        title.setForeground(UiTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Ha iniciado sesión como " + role.displayName() + " (" + session.role() + ")");
        subtitle.setFont(UiTheme.FONT_SUBTITLE.deriveFont(13.5f));
        subtitle.setForeground(UiTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(role.description());
        description.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        description.setForeground(UiTheme.TEXT);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        texts.add(title);
        texts.add(Box.createVerticalStrut(4));
        texts.add(subtitle);
        texts.add(Box.createVerticalStrut(6));
        texts.add(description);
        card.add(texts, BorderLayout.NORTH);

        // Fina línea horizontal separadora antes de la sesión activa
        JPanel sessionInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        sessionInfo.setOpaque(false);
        sessionInfo.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xF1F5F9)),
                new EmptyBorder(12, 0, 0, 0)));

        boolean unknownRole = role == UserRole.UNKNOWN;
        RoleTableRenderers.PillBadge statusBadge = new RoleTableRenderers.PillBadge(
                unknownRole ? "Rol no reconocido" : "Sesión activa",
                unknownRole ? UiTheme.WARNING_BG : new Color(0xDCFCE7),
                unknownRole ? UiTheme.WARNING_TEXT : new Color(0x15803D));

        JLabel expiration = new JLabel(
                "Token JWT protegido · Válido hasta: " + formatExpiration());
        expiration.setFont(UiTheme.FONT_SMALL);
        expiration.setForeground(UiTheme.TEXT_MUTED);

        sessionInfo.add(statusBadge);
        sessionInfo.add(Box.createHorizontalStrut(10));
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
        final boolean isRolesModule = "Roles y permisos".equalsIgnoreCase(module.title()) && onOpenRoles != null;

        JPanel card = new JPanel(new BorderLayout(0, 8)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                    // Borde general gris suave
                    g2.setColor(new Color(0xE2E8F0));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                    // Indicador azul vertical a la izquierda para el módulo activo (Roles y permisos)
                    if (isRolesModule) {
                        g2.setColor(UiTheme.PRIMARY);
                        g2.fillRoundRect(0, 0, 4, getHeight(), 4, 4);
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, isRolesModule ? 20 : 18, 16, 18));

        // Cabecera de la tarjeta con icono y título
        JPanel cardHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cardHeader.setOpaque(false);

        String iconName = getModuleIcon(module.title());
        cardHeader.add(new JLabel(new MaterialIcon(iconName, 20, UiTheme.PRIMARY)));

        JLabel title = new JLabel(module.title());
        title.setFont(UiTheme.FONT_BOLD.deriveFont(15.5f));
        title.setForeground(UiTheme.TEXT);
        cardHeader.add(title);
        card.add(cardHeader, BorderLayout.NORTH);

        // Descripción en el centro
        JTextArea description = createTextArea(
                module.description(), UiTheme.FONT_BASE.deriveFont(13f), UiTheme.TEXT_MUTED);
        description.setRows(2);
        card.add(description, BorderLayout.CENTER);

        card.add(buildModuleFooter(module, card, isRolesModule), BorderLayout.SOUTH);
        return card;
    }

    /**
     * Pie de la tarjeta: botón de acción si el módulo tiene una {@link ModuleAction}
     * registrada, «Disponible» para Roles y permisos, o «Próximamente» en caso contrario.
     */
    private JComponent buildModuleFooter(UserRole.Module module, JPanel card, boolean isRolesModule) {
        ModuleAction action = moduleActions.get(module.title());
        JComponent footer;

        if (action != null) {
            JButton actionButton = RoundedButton.primary(action.label());
            actionButton.setPreferredSize(new Dimension(190, 36));
            actionButton.addActionListener(event -> action.onClick().accept(this));

            JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            holder.setOpaque(false);
            holder.add(actionButton);
            footer = holder;
        } else if (isRolesModule) {
            JLabel availableLabel = new JLabel("Disponible");
            availableLabel.setFont(UiTheme.FONT_BOLD.deriveFont(13f));
            availableLabel.setForeground(UiTheme.PRIMARY);
            footer = availableLabel;

            makeClickable(card, this::openRoles);
        } else {
            JLabel soon = new JLabel("Próximamente");
            soon.setFont(UiTheme.FONT_SMALL);
            soon.setForeground(UiTheme.TEXT_MUTED);
            footer = soon;
        }

        return footer;
    }

    private void openRoles() {
        if (onOpenRoles != null) {
            onOpenRoles.accept(session);
        }
    }

    private void makeClickable(Component comp, Runnable action) {
        comp.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        comp.addMouseListener(new MouseAdapter() {
            private boolean pressed = false;

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    pressed = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (pressed && e.getButton() == MouseEvent.BUTTON1) {
                    pressed = false;
                    action.run();
                }
            }
        });

        if (comp instanceof java.awt.Container container) {
            for (Component child : container.getComponents()) {
                makeClickable(child, action);
            }
        }
    }

    private static String getModuleIcon(String title) {
        if (title == null) return "dashboard";
        return switch (title.toLowerCase()) {
            case "configuración" -> "tune";
            case "tipos de prueba" -> "science";
            case "roles y permisos" -> "admin_panel_settings";
            case "auditoría" -> "shield";
            case "integraciones y métricas" -> "hub";
            case "mis citas", "gestión de citas" -> "event";
            case "historial de pruebas" -> "history";
            case "notificaciones" -> "notifications";
            case "prescripción de pruebas" -> "assignment";
            case "informes clínicos" -> "description";
            case "estadísticas" -> "bar_chart";
            case "maestro de pacientes" -> "people";
            case "agendas y salas" -> "meeting_room";
            case "listas de espera" -> "hourglass_empty";
            default -> "dashboard";
        };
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
