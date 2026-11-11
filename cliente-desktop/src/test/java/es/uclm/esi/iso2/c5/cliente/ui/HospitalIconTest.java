package es.uclm.esi.iso2.c5.cliente.ui;

import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HospitalIconTest {

    @Test
    void loadsAndScalesThePngResource() {
        HospitalIcon icon = new HospitalIcon(52);

        assertEquals(52, icon.getIconWidth());
        assertEquals(52, icon.getIconHeight());
        assertTrue(paintedPixels(icon) > 0);
    }

    @Test
    void rejectsNonPositiveSizes() {
        assertThrows(IllegalArgumentException.class, () -> new HospitalIcon(0));
    }

    private static int paintedPixels(HospitalIcon icon) {
        int size = icon.getIconWidth();
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            icon.paintIcon(null, graphics, 0, 0);
        } finally {
            graphics.dispose();
        }

        int count = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if ((canvas.getRGB(x, y) >>> 24) != 0) {
                    count++;
                }
            }
        }
        return count;
    }
}
