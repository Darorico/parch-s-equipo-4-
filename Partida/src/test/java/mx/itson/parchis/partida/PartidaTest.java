package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import mx.itson.parchis.dtos.ColorFicha;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los turnos y del dado: CU-04 Lanzar dado, la regla del 6 y el ganador.
 */
class PartidaTest {

    private static final ColorFicha ROJO = ColorFicha.ROJO;
    private static final ColorFicha VERDE = ColorFicha.VERDE;
    private static final ColorFicha AMARILLO = ColorFicha.AMARILLO;

    private Partida partida;

    @BeforeEach
    void crearPartida() {
        partida = new Partida(List.of(ROJO, VERDE));
    }

    private Ficha rojo(int numero) {
        return partida.getTablero().ficha(ROJO, numero);
    }

    // ---------- Inicio ----------

    @Test
    void empiezaElPrimeroDelOrdenYLeTocaTirar() {
        assertEquals(ROJO, partida.getJugadorEnTurno());
        assertTrue(partida.esperandoTirada());
        assertNull(partida.getValorDado());
        assertFalse(partida.terminada());
    }

    @Test
    void unaPartidaEsDeDosACuatroJugadoresDeColoresDistintos() {
        assertThrows(IllegalArgumentException.class, () -> new Partida(List.of(ROJO)));
        assertThrows(IllegalArgumentException.class, () -> new Partida(List.of(ROJO, ROJO)));
    }

    // ---------- CU-04 Lanzar dado ----------

    @Test
    void soloTiraElJugadorEnTurno() {
        assertThrows(IllegalStateException.class, () -> partida.lanzarDado(VERDE, 5));
    }

    @Test
    void elDadoSoloDaDeUnoASeis() {
        assertThrows(IllegalArgumentException.class, () -> partida.lanzarDado(ROJO, 0));
        assertThrows(IllegalArgumentException.class, () -> partida.lanzarDado(ROJO, 7));
    }

    @Test
    void elDadoVirtualDaTodasLasCarasYNadaMas() {
        Dado dado = new Dado(new Random(42));
        Set<Integer> caras = new TreeSet<>();
        for (int i = 0; i < 600; i++) {
            caras.add(dado.lanzar());
        }
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), caras);
    }

    @Test
    void sinFichasQueMoverElTurnoPasaSolo() {
        List<Ficha> movibles = partida.lanzarDado(ROJO, 3); // todas en casa

        assertTrue(movibles.isEmpty());
        assertEquals(VERDE, partida.getJugadorEnTurno());
        assertTrue(partida.esperandoTirada());
    }

    @Test
    void noSePuedeTirarOtraVezSinMoverAntes() {
        partida.lanzarDado(ROJO, 5);

        assertThrows(IllegalStateException.class, () -> partida.lanzarDado(ROJO, 5));
    }

    @Test
    void noSePuedeMoverSinTirarAntes() {
        assertThrows(IllegalStateException.class, () -> partida.moverFicha(ROJO, 1));
    }

    // ---------- CU-05 y CU-06 dentro del turno ----------

    @Test
    void conUnCincoSacaUnaFichaYPasaElTurno() {
        List<Ficha> movibles = partida.lanzarDado(ROJO, 5);
        assertEquals(4, movibles.size());

        Movimiento m = partida.moverFicha(ROJO, 1);

        assertTrue(m.salioDeCasa());
        assertEquals(VERDE, partida.getJugadorEnTurno());
    }

    @Test
    void conUnCincoPuedeElegirNoSacarFicha() {
        rojo(1).setAvance(10);

        partida.lanzarDado(ROJO, 5);
        partida.moverFicha(ROJO, 1);

        assertEquals(15, rojo(1).getAvance());
        assertEquals(3, partida.getTablero().fichasDe(ROJO).stream().filter(Ficha::enCasa).count());
    }

    @Test
    void siEligeUnaFichaQueNoSeMuevePuedeElegirOtra() {
        rojo(1).setAvance(10);
        partida.lanzarDado(ROJO, 3);

        assertThrows(IllegalArgumentException.class, () -> partida.moverFicha(ROJO, 2)); // está en casa

        assertEquals(ROJO, partida.getJugadorEnTurno());
        assertEquals(3, partida.getValorDado());
        partida.moverFicha(ROJO, 1);
        assertEquals(13, rojo(1).getAvance());
    }

    @Test
    void losTurnosSiguenElOrdenYDanLaVuelta() {
        Partida deTres = new Partida(List.of(ROJO, VERDE, AMARILLO));

        deTres.lanzarDado(ROJO, 1);
        assertEquals(VERDE, deTres.getJugadorEnTurno());
        deTres.lanzarDado(VERDE, 2);
        assertEquals(AMARILLO, deTres.getJugadorEnTurno());
        deTres.lanzarDado(AMARILLO, 3);
        assertEquals(ROJO, deTres.getJugadorEnTurno());
    }

    // ---------- Regla del 6 ----------

    @Test
    void conUnSeisVuelveATirar() {
        rojo(1).setAvance(10);

        partida.lanzarDado(ROJO, 6);
        partida.moverFicha(ROJO, 1);

        assertEquals(ROJO, partida.getJugadorEnTurno());
        assertTrue(partida.esperandoTirada());
    }

    @Test
    void conUnSeisVuelveATirarAunqueNoPuedaMover() {
        partida.lanzarDado(ROJO, 6); // todas en casa

        assertEquals(ROJO, partida.getJugadorEnTurno());
        assertTrue(partida.esperandoTirada());
    }

    @Test
    void despuesDelTercerSeisSeguidoElTurnoPasa() {
        rojo(1).setAvance(10);

        for (int i = 0; i < 3; i++) {
            assertEquals(ROJO, partida.getJugadorEnTurno(), "Tirada " + (i + 1));
            partida.lanzarDado(ROJO, 6);
            partida.moverFicha(ROJO, 1);
        }

        assertEquals(VERDE, partida.getJugadorEnTurno());
        assertEquals(28, rojo(1).getAvance());
    }

    @Test
    void laCuentaDeSeisesEmpiezaDeNuevoEnCadaTurno() {
        partida.lanzarDado(ROJO, 6);
        partida.lanzarDado(ROJO, 6);
        partida.lanzarDado(ROJO, 2);       // pasa el turno con dos seises
        partida.lanzarDado(VERDE, 1);

        partida.lanzarDado(ROJO, 6);
        partida.lanzarDado(ROJO, 6);

        assertEquals(ROJO, partida.getJugadorEnTurno(), "Solo lleva dos seises en este turno");
    }

    // ---------- Ganador ----------

    @Test
    void ganaQuienMeteSusCuatroFichasALaMeta() {
        rojo(1).setAvance(Tablero.META);
        rojo(2).setAvance(Tablero.META);
        rojo(3).setAvance(Tablero.META);
        rojo(4).setAvance(68);

        partida.lanzarDado(ROJO, 3);
        Movimiento m = partida.moverFicha(ROJO, 4);

        assertTrue(m.llegoAMeta());
        assertTrue(partida.terminada());
        assertEquals(ROJO, partida.getGanador());
        assertFalse(partida.esperandoTirada());
        assertThrows(IllegalStateException.class, () -> partida.lanzarDado(ROJO, 6));
        assertThrows(IllegalStateException.class, () -> partida.lanzarDado(VERDE, 6));
    }

    @Test
    void siSacaSeisYGanaNoVuelveATirar() {
        rojo(1).setAvance(Tablero.META);
        rojo(2).setAvance(Tablero.META);
        rojo(3).setAvance(Tablero.META);
        rojo(4).setAvance(65);

        partida.lanzarDado(ROJO, 6);
        partida.moverFicha(ROJO, 4);

        assertEquals(ROJO, partida.getGanador());
        assertFalse(partida.esperandoTirada());
    }
}
