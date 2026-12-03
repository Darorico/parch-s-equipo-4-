package mx.itson.parchis.presentacion.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

class ControlSalaTest {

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
    void registroExitosoApareceEnLaLista() throws SalaException {
        JugadorDTO j = control.registrarJugador("Ana", ColorFicha.ROJO, 0);

        assertEquals("Ana", j.getNombre());
        assertEquals(1, control.obtenerJugadores().size());
    }

    @Test
    void elJugadorRegistradoQuedaComoJugadorLocal() throws SalaException {
        assertFalse(control.tieneJugadorLocal());
        assertNull(control.getJugadorLocal());

        JugadorDTO j = control.registrarJugador("Ana", ColorFicha.ROJO, 3);

        assertTrue(control.tieneJugadorLocal());
        assertEquals(j, control.getJugadorLocal());
        assertEquals(3, control.getJugadorLocal().getAvatar());
    }

    @Test
    void unaComputadoraNoPuedeRegistrarDosJugadores() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 0);

        assertThrows(IllegalStateException.class,
                () -> control.registrarJugador("Beto", ColorFicha.AZUL, 1));
        assertEquals(1, control.obtenerJugadores().size());
    }

    @Test
    void unRegistroConErrorNoDejaJugadorLocal() {
        assertThrows(SalaException.class, () -> control.registrarJugador("  ", ColorFicha.ROJO, 0));

        assertFalse(control.tieneJugadorLocal());
    }

    @Test
    void nombreVacioLanzaDatosIncompletos() {
        SalaException ex = assertThrows(SalaException.class,
                () -> control.registrarJugador("   ", ColorFicha.ROJO, 0));
        assertEquals(Motivo.DATOS_INCOMPLETOS, ex.getMotivo());
    }

    @Test
    void sinColorLanzaDatosIncompletos() {
        SalaException ex = assertThrows(SalaException.class,
                () -> control.registrarJugador("Ana", null, 0));
        assertEquals(Motivo.DATOS_INCOMPLETOS, ex.getMotivo());
    }

    @Test
    void nombreRepetidoLanzaNombreRepetido() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 0));

        SalaException ex = assertThrows(SalaException.class,
                () -> control.registrarJugador("ANA", ColorFicha.AZUL, 1));
        assertEquals(Motivo.NOMBRE_REPETIDO, ex.getMotivo());
        assertFalse(control.tieneJugadorLocal());
    }

    @Test
    void colorRepetidoLanzaColorOcupado() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 0));

        SalaException ex = assertThrows(SalaException.class,
                () -> control.registrarJugador("Beto", ColorFicha.ROJO, 1));
        assertEquals(Motivo.COLOR_OCUPADO, ex.getMotivo());
    }

    @Test
    void quintoJugadorLanzaSalaLlena() throws SalaException {
        llenarSala();

        SalaException ex = assertThrows(SalaException.class,
                () -> control.registrarJugador("Eva", ColorFicha.ROJO, 0));
        assertEquals(Motivo.SALA_LLENA, ex.getMotivo());
    }

    @Test
    void salaLlenaEsTrueConCuatroJugadores() throws SalaException {
        assertFalse(control.salaLlena());
        llenarSala();
        assertTrue(control.salaLlena());
    }

    @Test
    void coloresDisponiblesBajanConCadaRegistro() throws SalaException {
        assertEquals(4, control.coloresDisponibles().size());

        control.registrarJugador("Ana", ColorFicha.ROJO, 0);

        assertEquals(3, control.coloresDisponibles().size());
        assertFalse(control.coloresDisponibles().contains(ColorFicha.ROJO));
    }

    /** Cuatro jugadores de otras computadoras. */
    private void llenarSala() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 0));
        fachada.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 1));
        fachada.registrarJugador(new JugadorDTO("Carla", ColorFicha.AMARILLO, 2));
        fachada.registrarJugador(new JugadorDTO("Dani", ColorFicha.VERDE, 3));
    }
}
