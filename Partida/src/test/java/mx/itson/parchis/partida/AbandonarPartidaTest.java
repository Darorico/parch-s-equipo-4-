package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import org.junit.jupiter.api.Test;

/**
 * CU-04 Abandonar partida: reglas de la entidad Partida, sin red.
 */
class AbandonarPartidaTest {

    private static final ColorFicha ROJO = ColorFicha.ROJO;
    private static final ColorFicha VERDE = ColorFicha.VERDE;
    private static final ColorFicha AMARILLO = ColorFicha.AMARILLO;
    private static final ColorFicha AZUL = ColorFicha.AZUL;

    @Test
    void alAbandonarSusFichasSalenDelTablero() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO));

        assertTrue(partida.abandonar(VERDE));

        assertTrue(partida.getTablero().fichasDe(VERDE).isEmpty());
        assertEquals(8, partida.getTablero().getFichas().size());
        assertEquals(List.of(VERDE), partida.getAbandonaron());
        assertFalse(partida.sigueJugando(VERDE));
    }

    @Test
    void elTurnoDeQuienAbandonoSeSalta() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO));
        partida.abandonar(VERDE);

        partida.lanzarDado(ROJO, 3); // nadie puede mover: pasa el turno

        assertEquals(AMARILLO, partida.getJugadorEnTurno());
        partida.lanzarDado(AMARILLO, 3);
        assertEquals(ROJO, partida.getJugadorEnTurno());
    }

    @Test
    void siEraSuTurnoElTurnoPasaAlSiguienteAunqueHayaTirado() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO));
        partida.lanzarDado(ROJO, 5); // puede sacar ficha: espera su movimiento

        partida.abandonar(ROJO);

        assertEquals(VERDE, partida.getJugadorEnTurno());
        assertTrue(partida.esperandoTirada());
        assertNull(partida.getValorDado());
    }

    @Test
    void siSoloQuedaUnJugadorEseJugadorGana() {
        Partida partida = new Partida(List.of(ROJO, VERDE));

        partida.abandonar(ROJO);

        assertTrue(partida.terminada());
        assertEquals(VERDE, partida.getGanador());
        assertFalse(partida.esperandoTirada());
    }

    @Test
    void conCuatroJugadoresLaPartidaSigueHastaQueQuedeUno() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO, AZUL));

        partida.abandonar(AZUL);
        partida.abandonar(ROJO);
        assertFalse(partida.terminada());
        assertEquals(VERDE, partida.getJugadorEnTurno());

        partida.abandonar(VERDE);
        assertEquals(AMARILLO, partida.getGanador());
    }

    @Test
    void abandonarDosVecesOConLaPartidaTerminadaNoHaceNada() {
        Partida partida = new Partida(List.of(ROJO, VERDE));

        assertTrue(partida.abandonar(VERDE));
        assertFalse(partida.abandonar(VERDE));
        assertFalse(partida.abandonar(ROJO));
        assertEquals(ROJO, partida.getGanador());
    }

    @Test
    void quienAbandonoYaNoPuedeTirar() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO));
        partida.abandonar(ROJO);

        assertThrows(IllegalStateException.class, () -> partida.lanzarDado(ROJO, 5));
    }

    @Test
    void alQuitarSusFichasSeAbreLaBarreraQueTenia() {
        Partida partida = new Partida(List.of(ROJO, VERDE, AMARILLO));
        Tablero tablero = partida.getTablero();
        // Verde forma una barrera en la casilla 10 (avance 23 para verde: salida 55 + 23 = 78 -> 10).
        tablero.ficha(VERDE, 1).setAvance(23);
        tablero.ficha(VERDE, 2).setAvance(23);
        tablero.ficha(ROJO, 1).setAvance(3); // rojo esta en la casilla 7
        assertFalse(tablero.puedeMoverse(tablero.ficha(ROJO, 1), 5));

        partida.abandonar(VERDE);

        assertTrue(tablero.puedeMoverse(tablero.ficha(ROJO, 1), 5));
    }
}
