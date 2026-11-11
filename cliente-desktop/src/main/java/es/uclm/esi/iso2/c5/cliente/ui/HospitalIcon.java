package es.uclm.esi.iso2.c5.cliente.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * Icono de hospital cargado desde el recurso PNG {@code /images/hospital-icon.png}.
 *
 * La imagen se escala con interpolación de alta calidad al tamaño solicitado,
 * de modo que el icono se mantiene nítido en cualquier resolución. Para cambiar
 * el icono basta con sustituir el PNG incluido en el classpath.
 */
public final class HospitalIcon implements Icon {

    private static final String RESOURCE = "/images/hospital-icon.png";

    private final BufferedImage image;
    private final int size;

    public HospitalIcon(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("El tamaño del icono debe ser positivo");
        }
        this.size = size;
        this.image = scale(loadResource(), size);
    }

    private static BufferedImage loadResource() {
        BufferedImage source;
        try (InputStream stream = HospitalIcon.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException(
                        "No se encontró el recurso del icono: " + RESOURCE);
            }
            source = ImageIO.read(stream);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "No se pudo leer el recurso del icono: " + RESOURCE, ex);
        }
        if (source == null) {
            throw new IllegalStateException(
                    "El recurso del icono no es una imagen válida: " + RESOURCE);
        }
        return source;
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = scaled.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, size, size, null);
        } finally {
            graphics.dispose();
        }
        return scaled;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        graphics.drawImage(image, x, y, null);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
