package mx.itson.parchis.presentacion.componentes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.FichaDTO;
import mx.itson.parchis.presentacion.recursos.GeometriaTablero;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;

public class TableroPanel extends JPanel {

    private static final int CELDA = 30;
    private static final Color LINEA = new Color(0x9E9E9E);
    private static final Color INACTIVO = new Color(0xE0E0E0);
    private static final Color CENTRO = new Color(0xEEEEEE);

    private final IntConsumer alElegirFicha;
    private final List<Zona> zonas = new ArrayList<>();
    private EstadoPartidaDTO estado;

    private record Zona(int x, int y, int radio, int numero) {
    }

    public TableroPanel(IntConsumer alElegirFicha) {
        this.alElegirFicha = alElegirFicha;
        setPreferredSize(new Dimension(GeometriaTablero.LADO * CELDA + 1, GeometriaTablero.LADO * CELDA + 1));
        setBackground(Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                for (Zona z : zonas) {
                    if (e.getPoint().distance(z.x(), z.y()) <= z.radio() + 4) {
                        alElegirFicha.accept(z.numero());
                        return;
                    }
                }
            }
        });
    }

    public void setEstado(EstadoPartidaDTO estado) {
        this.estado = estado;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (estado == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (ColorFicha color : ColorFicha.values()) {
            dibujarCasa(g, color);
        }
        for (Point p : GeometriaTablero.RECORRIDO) {
            celda(g, p, Color.WHITE);
        }
        for (int fila = 8; fila <= 10; fila++) {
            for (int col = 8; col <= 10; col++) {
                celda(g, new Point(col, fila), CENTRO);
            }
        }
        for (ColorFicha color : ColorFicha.values()) {
            Color claro = colorClaro(color);
            for (int i = 0; i < 7; i++) {
                celda(g, GeometriaTablero.pasillo(color, i), claro);
            }
            celda(g, GeometriaTablero.meta(color), claro);
            celda(g, GeometriaTablero.salida(color), claro);
            g.setColor(activo(color) ? PaletaFichas.de(color) : LINEA);
            g.setStroke(new BasicStroke(3));
            Point s = GeometriaTablero.salida(color);
            g.drawRect(s.x * CELDA + 2, s.y * CELDA + 2, CELDA - 4, CELDA - 4);
            g.setStroke(new BasicStroke(1));
        }
        dibujarFichas(g);
        g.dispose();
    }

    private void dibujarCasa(Graphics2D g, ColorFicha color) {
        Point casa = GeometriaTablero.casa(color);
        int lado = GeometriaTablero.TAMANO_CASA * CELDA;
        g.setColor(activo(color) ? PaletaFichas.de(color) : INACTIVO);
        g.fillRect(casa.x * CELDA, casa.y * CELDA, lado, lado);
        g.setColor(Color.WHITE);
        int margen = CELDA + CELDA / 2;
        g.fillRect(casa.x * CELDA + margen, casa.y * CELDA + margen, lado - 2 * margen, lado - 2 * margen);
        g.setColor(LINEA);
        g.drawRect(casa.x * CELDA, casa.y * CELDA, lado, lado);
    }

    private void celda(Graphics2D g, Point p, Color relleno) {
        g.setColor(relleno);
        g.fillRect(p.x * CELDA, p.y * CELDA, CELDA, CELDA);
        g.setColor(LINEA);
        g.drawRect(p.x * CELDA, p.y * CELDA, CELDA, CELDA);
    }

    private void dibujarFichas(Graphics2D g) {
        zonas.clear();
        Map<Point, List<FichaDTO>> porCelda = new LinkedHashMap<>();
        for (FichaDTO f : estado.fichas()) {
            if (f.enCasa()) {
                Point p = GeometriaTablero.lugarEnCasa(f.color(), f.numero());
                dibujarFicha(g, f, p.x * CELDA + CELDA / 2, p.y * CELDA + CELDA / 2, CELDA * 2 / 3);
            } else {
                porCelda.computeIfAbsent(celdaDe(f), k -> new ArrayList<>()).add(f);
            }
        }
        porCelda.forEach((p, fichas) -> {
            int cx = p.x * CELDA + CELDA / 2;
            int cy = p.y * CELDA + CELDA / 2;
            if (fichas.size() == 1) {
                dibujarFicha(g, fichas.get(0), cx, cy, CELDA * 2 / 5);
                return;
            }
            int d = CELDA / 4;
            int[][] desplazamientos = {{-d, -d}, {d, d}, {d, -d}, {-d, d}};
            for (int i = 0; i < fichas.size(); i++) {
                int[] o = desplazamientos[i % desplazamientos.length];
                dibujarFicha(g, fichas.get(i), cx + o[0], cy + o[1], CELDA * 4 / 15);
            }
        });
    }

    private Point celdaDe(FichaDTO f) {
        if (f.enMeta()) {
            return GeometriaTablero.meta(f.color());
        }
        if (f.enPasillo()) {
            return GeometriaTablero.pasillo(f.color(), f.avance() - FichaDTO.PRIMERA_DEL_PASILLO);
        }
        return GeometriaTablero.RECORRIDO.get(f.casilla());
    }

    private void dibujarFicha(Graphics2D g, FichaDTO f, int cx, int cy, int radio) {
        boolean movible = f.color() == estado.miColor() && estado.esMiTurno()
                && estado.fichasQuePuedoMover().contains(f.numero());
        if (movible) {
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{4, 3}, 0));
            g.drawRect(cx - radio - 4, cy - radio - 4, 2 * radio + 8, 2 * radio + 8);
            zonas.add(new Zona(cx, cy, radio, f.numero()));
        }
        g.setColor(PaletaFichas.de(f.color()));
        g.fillOval(cx - radio, cy - radio, 2 * radio, 2 * radio);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2));
        g.drawOval(cx - radio, cy - radio, 2 * radio, 2 * radio);
        g.setStroke(new BasicStroke(1));
        g.setFont(getFont().deriveFont(Font.BOLD, Math.max(10f, radio * 0.9f)));
        FontMetrics fm = g.getFontMetrics();
        String texto = String.valueOf(f.numero());
        g.drawString(texto, cx - fm.stringWidth(texto) / 2, cy + fm.getAscent() / 2 - 2);
    }

    private boolean activo(ColorFicha color) {
        return estado.jugador(color) != null;
    }

    private Color colorClaro(ColorFicha color) {
        if (!activo(color)) {
            return INACTIVO;
        }
        Color c = PaletaFichas.de(color);
        return new Color((c.getRed() + 255 * 2) / 3, (c.getGreen() + 255 * 2) / 3, (c.getBlue() + 255 * 2) / 3);
    }
}
