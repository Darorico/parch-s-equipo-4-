package mx.itson.parchis.presentacion.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.fabricarsala.FabricaSala;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.interfaces.SalaException.Motivo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del CU-02 Iniciar partida desde el controlador de la pantalla de sala de espera.
 * La fachada se pide a la fabrica en modo mock para no depender de MySQL.
 */
class ControlSalaListoTest {

    private IFachadaSala fachada;
    private ControlSala control;

    @BeforeEach
    void preparar() {
        System.setProperty(FabricaSala.PROPIEDAD_MODO, FabricaSala.MODO_MOCK);
        fachada = FabricaSala.crearFachada();
        control = new ControlSala(fachada);
    }

    @AfterEach
    void limpiarPropiedad() {
        System.clearProperty(FabricaSala.PROPIEDAD_MODO);
    }

    @Test
    void elJugadorLocalConfirmaQueEstaListo() throws SalaException {
        JugadorDTO ana = control.registrarJugador("Ana", ColorFicha.ROJO, 0);

        control.confirmarListo();

        assertTrue(control.localListo());
        assertTrue(control.estaListo(ana));
        assertFalse(control.partidaIniciada());
    }

    @Test
    void sinJugadorRegistradoNoSePuedeConfirmarA1() {
        SalaException e = assertThrows(SalaException.class, control::confirmarListo);

        assertEquals(Motivo.NO_REGISTRADO, e.getMotivo());
    }

    @Test
    void conUnSoloJugadorNoHayJugadoresSuficientes() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 0);

        assertFalse(control.hayJugadoresSuficientes());
    }

    @Test
    void cuandoTodosEstanListosLaPartidaIniciaYSeVeElOrden() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 0);
        // Beto se registra y confirma desde "otra computadora" (otro controlador, misma sala)
        ControlSala otraPc = new ControlSala(fachada);
        otraPc.registrarJugador("Beto", ColorFicha.AZUL, 1);
        assertTrue(control.hayJugadoresSuficientes());

        control.confirmarListo();
        otraPc.confirmarListo();

        assertTrue(control.partidaIniciada());
        assertNotNull(control.obtenerInicioPartida().getJugadorInicial());
        assertEquals(control.obtenerInicioPartida(), otraPc.obtenerInicioPartida());
    }

    @Test
    void despuesDeIniciarYaNoSePuedeConfirmarA2() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 0);
        ControlSala otraPc = new ControlSala(fachada);
        otraPc.registrarJugador("Beto", ColorFicha.AZUL, 1);
        control.confirmarListo();
        otraPc.confirmarListo();

        SalaException e = assertThrows(SalaException.class, control::confirmarListo);

        assertEquals(Motivo.PARTIDA_INICIADA, e.getMotivo());
    }
}
