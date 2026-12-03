package mx.itson.parchis.presentacion.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.interfaces.SalaException.Motivo;
import org.junit.jupiter.api.Test;

class ControlSalaRedTest {

    private final SalaEnRed sala = new SalaEnRed();
    private final ControlSala control = new ControlSala(sala);

    @Test
    void sinCambiosNoHayAvisos() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);

        assertTrue(control.registrosPerdidos().isEmpty());
    }

    @Test
    void siOtraComputadoraGanaElNombreSeAvisaConA2() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);

        sala.llegaDeOtraComputadora(new JugadorDTO("ana", ColorFicha.AZUL, 2));

        List<SalaException> avisos = control.registrosPerdidos();
        assertEquals(1, avisos.size());
        assertEquals(Motivo.NOMBRE_REPETIDO, avisos.get(0).getMotivo());
    }

    @Test
    void siOtraComputadoraGanaElColorSeAvisaConA3() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);

        sala.llegaDeOtraComputadora(new JugadorDTO("Beto", ColorFicha.ROJO, 2));

        assertEquals(Motivo.COLOR_OCUPADO, control.registrosPerdidos().get(0).getMotivo());
    }

    @Test
    void elAvisoSoloSeDaUnaVez() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);
        sala.llegaDeOtraComputadora(new JugadorDTO("ana", ColorFicha.AZUL, 2));

        control.registrosPerdidos();

        assertTrue(control.registrosPerdidos().isEmpty());
    }

    @Test
    void trasPerderSuLugarLaComputadoraPuedeRegistrarOtroJugador() throws SalaException {
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);
        sala.llegaDeOtraComputadora(new JugadorDTO("ana", ColorFicha.AZUL, 2));

        control.registrosPerdidos();

        assertTrue(!control.tieneJugadorLocal());
        control.registrarJugador("Ana2", ColorFicha.ROJO, 1);
        assertTrue(control.tieneJugadorLocal());
    }

    @Test
    void soloSeAvisaDeLosJugadoresDeEstaComputadora() throws SalaException {
        sala.agregarRemoto(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        control.registrarJugador("Ana", ColorFicha.ROJO, 1);

        sala.llegaDeOtraComputadora(new JugadorDTO("Carla", ColorFicha.AZUL, 3));

        assertTrue(control.registrosPerdidos().isEmpty());
    }

    private static final class SalaEnRed implements IFachadaSala {

        private final List<JugadorDTO> jugadores = new ArrayList<>();

        @Override
        public JugadorDTO registrarJugador(JugadorDTO jugador) {
            jugadores.add(jugador);
            return jugador;
        }

        @Override
        public List<JugadorDTO> obtenerJugadores() {
            return List.copyOf(jugadores);
        }

        @Override
        public void confirmarListo(String nombre) {
            // Estas pruebas no usan el CU-02
        }

        @Override
        public List<JugadorDTO> obtenerJugadoresListos() {
            return List.of();
        }

        @Override
        public InicioPartidaDTO obtenerInicioPartida() {
            return null;
        }

        void agregarRemoto(JugadorDTO jugador) {
            jugadores.add(jugador);
        }

        void llegaDeOtraComputadora(JugadorDTO masAntiguo) {
            jugadores.removeIf(j -> j.getNombre().equalsIgnoreCase(masAntiguo.getNombre())
                    || j.getColor() == masAntiguo.getColor());
            jugadores.add(0, masAntiguo);
        }
    }
}
