package es.uclm.esi.iso2.c5.cliente;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesktopApplicationTest {

    @BeforeAll
    static void configureHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    @Test
    @DisplayName("DesktopApplication tiene constructor privado")
    void testConstructorIsPrivate() throws Exception {
        Constructor<DesktopApplication> constructor = DesktopApplication.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        constructor.setAccessible(true);
        DesktopApplication app = constructor.newInstance();
        assertNotNull(app);
    }

    @Test
    @DisplayName("DesktopApplication.configureLookAndFeel configura fuentes UIManager sin error")
    void testConfigureLookAndFeel() throws Exception {
        Method method = DesktopApplication.class.getDeclaredMethod("configureLookAndFeel");
        method.setAccessible(true);
        method.invoke(null);
    }

    @Test
    @DisplayName("DesktopApplication.loadConfiguration carga configuración válida")
    void testLoadConfiguration() throws Exception {
        Method method = DesktopApplication.class.getDeclaredMethod("loadConfiguration");
        method.setAccessible(true);
        Object result = method.invoke(null);
        assertNotNull(result);
    }
}
