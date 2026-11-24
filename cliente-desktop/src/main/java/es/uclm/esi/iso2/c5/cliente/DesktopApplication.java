package es.uclm.esi.iso2.c5.cliente;

import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.config.AppConfigLoader;
import es.uclm.esi.iso2.c5.cliente.net.AuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpAuthApiClient;
import es.uclm.esi.iso2.c5.cliente.net.HttpPatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.security.EncryptedFileTokenStore;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.AppNavigator;
import es.uclm.esi.iso2.c5.cliente.ui.UiTheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.util.Optional;

/**
 * Punto de entrada del cliente de escritorio.
 *
 * Composición de dependencias: configuración de la API, clientes HTTP
 * (autenticación y pacientes), almacén cifrado de sesión y navegador Swing.
 */
public final class DesktopApplication {

    private DesktopApplication() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(DesktopApplication::start);
    }

    private static void start() {
        configureLookAndFeel();
        Optional<AppConfig> config = loadConfiguration();
        config.ifPresent(DesktopApplication::startApplication);
    }

    private static Optional<AppConfig> loadConfiguration() {
        Optional<AppConfig> config;

        try {
            config = Optional.of(AppConfigLoader.createDefault().load());
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(
                    null,
                    "La configuración del servidor no es válida:\n" + ex.getMessage(),
                    "Error de configuración",
                    JOptionPane.ERROR_MESSAGE);
            config = Optional.empty();
        }

        return config;
    }

    private static void startApplication(AppConfig config) {
        TokenStore tokenStore = EncryptedFileTokenStore.createDefault();
        AuthApiClient authApiClient = HttpAuthApiClient.create(config);
        PatientApiClient patientApiClient = HttpPatientApiClient.create(config);

        AppNavigator navigator = new AppNavigator(authApiClient, patientApiClient, tokenStore, config);
        navigator.start();
    }

    private static void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ex) {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Se mantiene el Look & Feel por defecto de la JVM.
            }
        }

        UIManager.put("OptionPane.messageFont", UiTheme.FONT_BASE);
        UIManager.put("OptionPane.buttonFont", UiTheme.FONT_BASE);
        UIManager.put("Label.font", UiTheme.FONT_BASE);
        UIManager.put("Button.font", UiTheme.FONT_BASE);
        UIManager.put("TextField.font", UiTheme.FONT_BASE);
        UIManager.put("PasswordField.font", UiTheme.FONT_BASE);
        UIManager.put("TextArea.font", UiTheme.FONT_BASE);
        UIManager.put("Table.font", UiTheme.FONT_BASE);
        UIManager.put("List.font", UiTheme.FONT_BASE);
        UIManager.put("OptionPane.messageFont", UiTheme.FONT_BASE.deriveFont(Font.PLAIN));
    }
}
