package mx.itson.parchis.presentacion.recursos;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

public final class Avatares {

    public static final int TOTAL = 6;

    private static final String RUTA = "/avatares/avatar%d.png";
    private static final Map<Integer, BufferedImage> CACHE = new ConcurrentHashMap<>();

    private Avatares() {
    }

    public static BufferedImage imagen(int avatar) {
        return CACHE.computeIfAbsent(avatar, Avatares::cargar);
    }


    public static boolean existe(int avatar) {
        return avatar >= 0 && avatar < TOTAL
                && Avatares.class.getResource(String.format(RUTA, avatar)) != null;
    }

    private static BufferedImage cargar(int avatar) {
        if (avatar >= 0 && avatar < TOTAL) {
            try (InputStream in = Avatares.class.getResourceAsStream(String.format(RUTA, avatar))) {
                if (in != null) {
                    BufferedImage imagen = ImageIO.read(in);
                    if (imagen != null) {
                        return imagen;
                    }
                }
            } catch (IOException e) {
            }
        }
        return relleno(avatar);
    }

    private static BufferedImage relleno(int avatar) {
        int d = 128;
        BufferedImage img = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0xCFD8DC));
        g.fillOval(0, 0, d, d);
        g.setColor(new Color(0x546E7A));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 56));
        String texto = avatar >= 0 ? Integer.toString(avatar + 1) : "?";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(texto, (d - fm.stringWidth(texto)) / 2, (d - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
        return img;
    }
}
