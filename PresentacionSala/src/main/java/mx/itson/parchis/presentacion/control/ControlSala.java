package mx.itson.parchis.presentacion.control;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.fabricarsala.FabricaSala;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.interfaces.SalaException.Motivo;


public class ControlSala {

    private final IFachadaSala fachada;
    private JugadorDTO jugadorLocal;

    public ControlSala(IFachadaSala fachada) {
        this.fachada = fachada;
    }

    public ControlSala() {
        this(FabricaSala.crearFachada());
    }

    public JugadorDTO registrarJugador(String nombre, ColorFicha color, int avatar) throws SalaException {
        if (jugadorLocal != null) {
            throw new IllegalStateException("Esta computadora ya registro a su jugador: "
                    + jugadorLocal.getNombre());
        }
        jugadorLocal = fachada.registrarJugador(new JugadorDTO(nombre, color, avatar));
        return jugadorLocal;
    }

    public JugadorDTO getJugadorLocal() {
        return jugadorLocal;
    }

    public boolean tieneJugadorLocal() {
        return jugadorLocal != null;
    }

    public List<JugadorDTO> obtenerJugadores() {
        return fachada.obtenerJugadores();
    }

    public List<ColorFicha> coloresDisponibles() {
        Set<ColorFicha> usados = fachada.obtenerJugadores().stream()
                .map(JugadorDTO::getColor)
                .collect(Collectors.toSet());
        return Arrays.stream(ColorFicha.values())
                .filter(c -> !usados.contains(c))
                .toList();
    }

    public boolean salaLlena() {
        return fachada.obtenerJugadores().size() >= IFachadaSala.MAX_JUGADORES;
    }

    public List<SalaException> registrosPerdidos() {
        List<SalaException> avisos = new ArrayList<>();
        if (jugadorLocal == null) {
            return avisos;
        }
        List<JugadorDTO> enSala = fachada.obtenerJugadores();
        if (!enSala.contains(jugadorLocal)) {
            avisos.add(motivoDeSalida(jugadorLocal, enSala));
            jugadorLocal = null;
        }
        return avisos;
    }

    private static SalaException motivoDeSalida(JugadorDTO mio, List<JugadorDTO> enSala) {
        String nombre = "\"" + mio.getNombre() + "\"";
        if (enSala.stream().anyMatch(j -> j.getNombre().equalsIgnoreCase(mio.getNombre()))) {
            return new SalaException(Motivo.NOMBRE_REPETIDO, nombre + " salio de la sala: en otra computadora"
                    + " se registro ese nombre antes. Regístrate con otro nombre");
        }
        if (enSala.stream().anyMatch(j -> j.getColor() == mio.getColor())) {
            return new SalaException(Motivo.COLOR_OCUPADO, nombre + " salio de la sala: en otra computadora"
                    + " se registro el color " + mio.getColor() + " antes. Registrate con otro color");
        }
        return new SalaException(Motivo.SALA_LLENA, nombre + " salio de la sala: se lleno con jugadores"
                + " que se registraron antes en otras computadoras");
    }
}
