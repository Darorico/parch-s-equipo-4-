package mx.itson.parchis.presentacion.componentes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

public class DadoIcono implements Icon {

    private static final int[][][] PUNTOS = {
        {},
        {{1, 1}},
        {{0, 0}, {2, 2}},
        {{0, 0}, {1, 1}, {2, 2}},
        {{0, 0}, {2, 0}, {0, 2}, {2, 2}},
        {{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}},
        {{0, 0}, {2, 0}, {0, 1}, {2, 1}, {0, 2}, {2, 2}}
    };

    private final int valor;
    private final int tamano;

    public DadoIcono(int valor, int tamano) {
        this.valor = valor;
        this.tamano = tamano;
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(x, y, tamano - 1, tamano - 1);
        g.setColor(Color.DARK_GRAY);
        g.setStroke(new BasicStroke(2));
        g.drawRect(x + 1, y + 1, tamano - 3, tamano - 3);
        int paso = tamano / 4;
        int punto = tamano / 6;
        for (int[] p : PUNTOS[valor]) {
            int cx = x + paso + p[0] * paso;
            int cy = y + paso + p[1] * paso;
            g.fillOval(cx - punto / 2, cy - punto / 2, punto, punto);
        }
        g.dispose();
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
