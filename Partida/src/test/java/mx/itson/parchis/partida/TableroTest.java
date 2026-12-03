package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las reglas de movimiento: CU-05 Liberar ficha, CU-06 Mover ficha,
 * CU-07 Capturar ficha y CU-08 Bloquear camino.
 *
 * Rojo sale de la casilla 4 y azul de la 21, así que una ficha roja con avance N está en
 * la casilla 4 + N, y una azul en la casilla (21 + N) mod 68.
 */
class TableroTest {

    private Tablero tablero;

    @BeforeEach
    void crearTablero() {
        tablero = new Tablero(List.of(ColorFicha.ROJO, ColorFicha.AZUL));
    }

    private Ficha rojo(int numero) {
        return tablero.ficha(ColorFicha.ROJO, numero);
    }

    private Ficha azul(int numero) {
        return tablero.ficha(ColorFicha.AZUL, numero);
    }

    /** Pone una ficha azul en esa casilla del recorrido. */
    private void azulEnCasilla(int numero, int casilla) {
        int avance = Math.floorMod(casilla - Tablero.salidaDe(ColorFicha.AZUL), Tablero.CASILLAS_RECORRIDO);
        azul(numero).setAvance(avance);
    }

    // ---------- Forma del tablero ----------

    @Test
    void cadaJugadorEmpiezaConSusCuatroFichasEnCasa() {
        assertEquals(4, tablero.fichasDe(ColorFicha.ROJO).size());
        assertEquals(4, tablero.fichasDe(ColorFicha.AZUL).size());
        assertTrue(tablero.getFichas().stream().allMatch(Ficha::enCasa));
        assertEquals(0, tablero.fichasDe(ColorFicha.VERDE).size(), "Un color que no juega no tiene fichas");
    }

    @Test
    void laCasillaDelRecorridoDaLaVueltaAlTablero() {
        assertEquals(4, Tablero.casillaDelRecorrido(ColorFicha.ROJO, 0));
        assertEquals(7, Tablero.casillaDelRecorrido(ColorFicha.VERDE, 20)); // 55 + 20 = 75 -> 7
        assertEquals(67, Tablero.casillaDelRecorrido(ColorFicha.ROJO, Tablero.ENTRADA_PASILLO));
    }

    // ---------- CU-05 Liberar ficha ----------

    @Test
    void conUnCincoLaFichaSaleASuSalida() {
        Movimiento m = tablero.mover(rojo(1), 5);

        assertTrue(m.salioDeCasa());
        assertEquals(0, rojo(1).getAvance());
        assertEquals(List.of(rojo(1)), tablero.fichasEnCasilla(4));
    }

    @Test
    void sinUnCincoLaFichaNoSaleDeSuCasa() {
        for (int valor = 1; valor <= 6; valor++) {
            if (valor != 5) {
                assertFalse(tablero.puedeMoverse(rojo(1), valor), "No debe salir con un " + valor);
            }
        }
        assertThrows(IllegalArgumentException.class, () -> tablero.mover(rojo(1), 3));
        assertTrue(rojo(1).enCasa());
    }

    @Test
    void noSaleSiYaHayDosFichasSuyasEnLaSalida() {
        rojo(1).setAvance(0);
        rojo(2).setAvance(0);

        assertFalse(tablero.puedeMoverse(rojo(3), 5));
    }

    @Test
    void alSalirCapturaALaRivalQueEsteEnSuSalida() {
        azulEnCasilla(1, 4);

        Movimiento m = tablero.mover(rojo(1), 5);

        assertTrue(m.huboCaptura());
        assertEquals(ColorFicha.AZUL, m.colorCapturado());
        assertEquals(1, m.fichaCapturada());
        assertTrue(azul(1).enCasa());
    }

    // ---------- CU-06 Mover ficha ----------

    @Test
    void laFichaAvanzaLoQueDiceElDado() {
        rojo(1).setAvance(10);

        Movimiento m = tablero.mover(rojo(1), 4);

        assertEquals(10, m.desde());
        assertEquals(14, m.hasta());
        assertFalse(m.huboCaptura());
        assertEquals(14, rojo(1).getAvance());
    }

    @Test
    void despuesDeLaEntradaLaFichaSigueEnSuPasillo() {
        rojo(1).setAvance(62);

        tablero.mover(rojo(1), 4);

        assertEquals(66, rojo(1).getAvance());
        assertFalse(rojo(1).enRecorrido());
    }

    @Test
    void entraALaMetaConElNumeroExacto() {
        rojo(1).setAvance(68);

        Movimiento m = tablero.mover(rojo(1), 3);

        assertTrue(m.llegoAMeta());
        assertTrue(rojo(1).enMeta());
        assertEquals(1, tablero.fichasEnMeta(ColorFicha.ROJO));
    }

    @Test
    void siSePasaDeLaMetaNoSePuedeMover() {
        rojo(1).setAvance(68);

        assertFalse(tablero.puedeMoverse(rojo(1), 4));
    }

    @Test
    void unaFichaEnLaMetaYaNoSeMueve() {
        rojo(1).setAvance(Tablero.META);

        assertFalse(tablero.puedeMoverse(rojo(1), 1));
    }

    // ---------- CU-07 Capturar ficha ----------

    @Test
    void siCaeSobreUnaRivalEstaRegresaASuCasa() {
        rojo(1).setAvance(0);   // casilla 4
        azulEnCasilla(2, 7);

        Movimiento m = tablero.mover(rojo(1), 3);

        assertTrue(m.huboCaptura());
        assertEquals(2, m.fichaCapturada());
        assertTrue(azul(2).enCasa());
        assertEquals(List.of(rojo(1)), tablero.fichasEnCasilla(7));
    }

    @Test
    void caerSobreUnaFichaPropiaNoLaCaptura() {
        rojo(1).setAvance(3);
        rojo(2).setAvance(5);

        Movimiento m = tablero.mover(rojo(1), 2);

        assertFalse(m.huboCaptura());
        assertEquals(2, tablero.fichasEnCasilla(9).size());
    }

    // ---------- CU-08 Bloquear camino ----------

    @Test
    void dosFichasDelMismoColorSonUnaBarrera() {
        azulEnCasilla(1, 10);
        assertFalse(tablero.hayBarreraRival(10, ColorFicha.ROJO));

        azulEnCasilla(2, 10);

        assertTrue(tablero.hayBarreraRival(10, ColorFicha.ROJO));
        assertFalse(tablero.hayBarreraRival(10, ColorFicha.AZUL), "La barrera no es rival para su color");
    }

    @Test
    void unaRivalNoPuedeCaerEnLaBarrera() {
        azulEnCasilla(1, 10);
        azulEnCasilla(2, 10);
        rojo(1).setAvance(0); // casilla 4

        assertFalse(tablero.puedeMoverse(rojo(1), 6));
    }

    @Test
    void unaRivalNoPuedePasarPorLaBarrera() {
        azulEnCasilla(1, 10);
        azulEnCasilla(2, 10);
        rojo(1).setAvance(3); // casilla 7

        assertFalse(tablero.puedeMoverse(rojo(1), 5), "Pasaría por la casilla 10");
        assertTrue(tablero.puedeMoverse(rojo(1), 2), "Se queda antes de la barrera");
    }

    @Test
    void unaRivalNoPuedeSalirSiHayBarreraEnSuSalida() {
        azulEnCasilla(1, 4);
        azulEnCasilla(2, 4);

        assertFalse(tablero.puedeMoverse(rojo(1), 5));
    }

    @Test
    void laBarreraTambienCierraLaEntradaAlPasillo() {
        azulEnCasilla(1, 67); // la entrada al pasillo rojo
        azulEnCasilla(2, 67);
        rojo(1).setAvance(60);

        assertFalse(tablero.puedeMoverse(rojo(1), 5));
    }

    @Test
    void unaFichaPuedePasarPorUnaBarreraDeSuColor() {
        rojo(1).setAvance(6);
        rojo(2).setAvance(6);
        rojo(3).setAvance(3);

        assertTrue(tablero.puedeMoverse(rojo(3), 5));
    }

    @Test
    void noCabeUnaTerceraFichaEnLaBarrera() {
        rojo(1).setAvance(6);
        rojo(2).setAvance(6);
        rojo(3).setAvance(3);

        assertFalse(tablero.puedeMoverse(rojo(3), 3));
    }

    @Test
    void soloSePuedenMoverLasFichasQueTienenMovimiento() {
        rojo(1).setAvance(10);

        assertEquals(List.of(rojo(1)), tablero.fichasQueSePuedenMover(ColorFicha.ROJO, 3));
        assertEquals(4, tablero.fichasQueSePuedenMover(ColorFicha.ROJO, 5).size(),
                "Con un 5 puede sacar una de las tres de su casa o mover la que ya salió");
    }
}
