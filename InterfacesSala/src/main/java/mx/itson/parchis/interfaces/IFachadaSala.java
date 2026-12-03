package mx.itson.parchis.interfaces;

import java.util.List;
import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;

/**
 * Fachada del subsistema Sala. La presentación solo conoce esta interfaz;
 * la implementación (mock o real) la decide la fábrica.
 *
 * IMPORTANTE: no cambiar esta interfaz sin avisar al equipo y actualizar StarUML.
 */
public interface IFachadaSala {

    /** Máximo de jugadores en una sala. */
    int MAX_JUGADORES = 4;

    /**
     * CU-01 Registrar jugador.
     *
     * @param jugador nombre, color y avatar elegidos
     * @return el jugador tal como quedó registrado
     * @throws SalaException A1 datos incompletos, A2 nombre repetido,
     *                       A3 color ocupado o sala llena
     */
    JugadorDTO registrarJugador(JugadorDTO jugador) throws SalaException;

    /**
     * @return los jugadores registrados en la sala, en orden de registro
     */
    List<JugadorDTO> obtenerJugadores();

    /** Minimo de jugadores registrados para poder iniciar la partida (CU-02). */
    int MIN_JUGADORES = 2;

    /**
     * CU-02 Iniciar partida: el jugador confirma que esta listo.
     *
     * Cuando hay al menos MIN_JUGADORES registrados y todos confirmaron, la partida inicia
     * sola: se elige al azar quien empieza y los turnos siguen en sentido horario.
     * Confirmar dos veces no es error: el jugador ya estaba listo.
     *
     * @param nombre nombre del jugador que confirma
     * @throws SalaException A1 el jugador no esta en la sala, A2 la partida ya inicio
     */
    void confirmarListo(String nombre) throws SalaException;

    /**
     * @return los jugadores de la sala que ya confirmaron que estan listos, en orden de registro
     */
    List<JugadorDTO> obtenerJugadoresListos();

    /**
     * @return el orden de turnos de la partida, o null si la partida todavia no inicia
     */
    InicioPartidaDTO obtenerInicioPartida();
}
