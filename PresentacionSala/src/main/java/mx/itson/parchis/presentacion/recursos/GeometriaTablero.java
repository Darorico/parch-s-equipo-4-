package mx.itson.parchis.presentacion.recursos;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * Tablero de 19 x 19 celdas. Cada Point es (columna, fila).
 */
public final class GeometriaTablero {

    public static final int LADO = 19;
    public static final int TAMANO_CASA = 8;

    public static final List<Point> RECORRIDO = construirRecorrido();

    private static final Map<ColorFicha, Integer> SALIDAS = Map.of(
            ColorFicha.ROJO, 4,
            ColorFicha.AZUL, 21,
            ColorFicha.AMARILLO, 38,
            ColorFicha.VERDE, 55);

    private static final Map<ColorFicha, Point> CASAS = Map.of(
            ColorFicha.ROJO, new Point(0, 0),
            ColorFicha.VERDE, new Point(11, 0),
            ColorFicha.AMARILLO, new Point(11, 11),
            ColorFicha.AZUL, new Point(0, 11));

    private static final Map<ColorFicha, Point> METAS = Map.of(
            ColorFicha.ROJO, new Point(9, 8),
            ColorFicha.VERDE, new Point(10, 9),
            ColorFicha.AMARILLO, new Point(9, 10),
            ColorFicha.AZUL, new Point(8, 9));

    private GeometriaTablero() {
    }

    public static Point casa(ColorFicha color) {
        return CASAS.get(color);
    }

    public static Point salida(ColorFicha color) {
        return RECORRIDO.get(SALIDAS.get(color));
    }

    public static Point meta(ColorFicha color) {
        return METAS.get(color);
    }

    public static Point pasillo(ColorFicha color, int indice) {
        return switch (color) {
            case ROJO -> new Point(9, 1 + indice);
            case AZUL -> new Point(1 + indice, 9);
            case AMARILLO -> new Point(9, 17 - indice);
            case VERDE -> new Point(17 - indice, 9);
        };
    }

    public static Point lugarEnCasa(ColorFicha color, int numeroFicha) {
        Point casa = casa(color);
        int i = numeroFicha - 1;
        return new Point(casa.x + 2 + (i % 2) * 3, casa.y + 2 + (i / 2) * 3);
    }

    private static List<Point> construirRecorrido() {
        List<Point> r = new ArrayList<>();
        for (int fila = 0; fila <= 7; fila++) {
            r.add(new Point(8, fila));
        }
        for (int col = 7; col >= 0; col--) {
            r.add(new Point(col, 8));
        }
        r.add(new Point(0, 9));
        for (int col = 0; col <= 7; col++) {
            r.add(new Point(col, 10));
        }
        for (int fila = 11; fila <= 18; fila++) {
            r.add(new Point(8, fila));
        }
        r.add(new Point(9, 18));
        for (int fila = 18; fila >= 11; fila--) {
            r.add(new Point(10, fila));
        }
        for (int col = 11; col <= 18; col++) {
            r.add(new Point(col, 10));
        }
        r.add(new Point(18, 9));
        for (int col = 18; col >= 11; col--) {
            r.add(new Point(col, 8));
        }
        for (int fila = 7; fila >= 0; fila--) {
            r.add(new Point(10, fila));
        }
        r.add(new Point(9, 0));
        return List.copyOf(r);
    }
}
