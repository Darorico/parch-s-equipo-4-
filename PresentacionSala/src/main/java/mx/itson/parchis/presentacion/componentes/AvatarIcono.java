package mx.itson.parchis.presentacion.componentes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import javax.swing.Icon;
import mx.itson.parchis.presentacion.recursos.Avatares;

public class AvatarIcono implements Icon {

    private final int avatar;
    private final Color aro;
    private final int tamano;
    private final boolean resaltado;

    /**
     * @param avatar número de avatar (0 a Avatares.TOTAL - 1), o -1 para un lugar vacío
     * @param aro color del aro (color de la ficha)
     * @param tamano ancho y alto en pixeles
     * @param resaltado true para dibujar un aro extra (avatar elegido en el selector)
     */
    public AvatarIcono(int avatar, Color aro, int tamano, boolean resaltado) {
        this.avatar = avatar;
        this.aro = aro;
        this.tamano = tamano;
        this.resaltado = resaltado;
    }

    public AvatarIcono(int avatar, Color aro, int tamano) {
        this(avatar, aro, tamano, false);
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int grosor = Math.max(3, tamano / 14);
            int margen = resaltado ? grosor + 2 : 1;
            int d = tamano - 2 * margen;

            if (avatar < 0) {
                dibujarVacio(g, x + margen, y + margen, d, grosor);
                return;
            }

            if (resaltado) {
                g.setColor(new Color(aro.getRed(), aro.getGreen(), aro.getBlue(), 70));
                g.fill(new Ellipse2D.Double(x, y, tamano, tamano));
            }

            int interior = d - 2 * grosor;
            Shape circulo = new Ellipse2D.Double(x + margen + grosor, y + margen + grosor, interior, interior);
            Graphics2D recorte = (Graphics2D) g.create();
            recorte.setClip(circulo);
            recorte.setColor(Color.WHITE);
            recorte.fill(circulo);
            recorte.drawImage(Avatares.imagen(avatar), x + margen + grosor, y + margen + grosor,
                    interior, interior, null);
            recorte.dispose();

            g.setStroke(new BasicStroke(grosor));
            g.setColor(aro);
            double mitad = grosor / 2.0;
            g.draw(new Ellipse2D.Double(x + margen + mitad, y + margen + mitad, d - grosor, d - grosor));
        } finally {
            g.dispose();
        }
    }

    private void dibujarVacio(Graphics2D g, int x, int y, int d, int grosor) {
        g.setColor(new Color(0xF1F3F4));
        g.fill(new Ellipse2D.Double(x, y, d, d));
        g.setColor(new Color(0x9AA0A6));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                new float[] {6f, 6f}, 0f));
        g.draw(new Ellipse2D.Double(x + 1, y + 1, d - 2, d - 2));
    }

    @Override
    public int getIconWidth() {
        return tamano;
    }

    @Override
    public int getIconHeight() {
        return tamano;
    }
}
