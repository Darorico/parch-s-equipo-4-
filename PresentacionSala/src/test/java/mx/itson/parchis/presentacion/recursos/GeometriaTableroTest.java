package mx.itson.parchis.presentacion.recursos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.util.HashSet;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import org.junit.jupiter.api.Test;

class GeometriaTableroTest {

    private static boolean juntas(Point a, Point b) {
        return Math.max(Math.abs(a.x - b.x), Math.abs(a.y - b.y)) == 1;
    }

    @Test
    void elRecorridoTiene68CasillasDistintas() {
        assertEquals(68, GeometriaTablero.RECORRIDO.size());
        assertEquals(68, new HashSet<>(GeometriaTablero.RECORRIDO).size());
    }

    @Test
    void cadaCasillaDelRecorridoEstaJuntoALaSiguiente() {
        List<Point> r = GeometriaTablero.RECORRIDO;
        for (int i = 0; i < r.size(); i++) {
            assertTrue(juntas(r.get(i), r.get((i + 1) % r.size())), "Casilla " + i);
        }
    }

    @Test
    void elPasilloEmpiezaJuntoALaEntradaYTerminaJuntoALaMeta() {
        int[] entradas = {67, 16, 33, 50};
        ColorFicha[] colores = {ColorFicha.ROJO, ColorFicha.AZUL, ColorFicha.AMARILLO, ColorFicha.VERDE};
        for (int i = 0; i < colores.length; i++) {
            ColorFicha c = colores[i];
            assertTrue(juntas(GeometriaTablero.RECORRIDO.get(entradas[i]), GeometriaTablero.pasillo(c, 0)), c.name());
            assertTrue(juntas(GeometriaTablero.pasillo(c, 6), GeometriaTablero.meta(c)), c.name());
        }
    }

    @Test
    void laSalidaDeCadaColorEstaJuntoASuCasa() {
        for (ColorFicha c : ColorFicha.values()) {
            Point salida = GeometriaTablero.salida(c);
            Point casa = GeometriaTablero.casa(c);
            boolean pegada = salida.x >= casa.x - 1 && salida.x <= casa.x + GeometriaTablero.TAMANO_CASA
                    && salida.y >= casa.y - 1 && salida.y <= casa.y + GeometriaTablero.TAMANO_CASA;
            assertTrue(pegada, c.name());
        }
    }
}
