package mx.itson.parchis.dtos;

import java.util.List;
import java.util.Objects;

/**
 * Resultado del CU-02 Iniciar partida: los jugadores de la partida en el orden de sus turnos.
 *
 * El primero de la lista es el jugador que empieza (elegido al azar) y los demas siguen
 * en sentido horario segun su color. Este orden se mantiene durante toda la partida.
 * Es inmutable: solo lleva datos.
 */
public class InicioPartidaDTO {

    private final List<JugadorDTO> ordenTurnos;

    public InicioPartidaDTO(List<JugadorDTO> ordenTurnos) {
        this.ordenTurnos = List.copyOf(ordenTurnos);
    }

    /** Jugadores en el orden en que les toca el turno; el primero es el que empieza. */
    public List<JugadorDTO> getOrdenTurnos() {
        return ordenTurnos;
    }

    /** Jugador al que le toca el primer turno. */
    public JugadorDTO getJugadorInicial() {
        return ordenTurnos.get(0);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InicioPartidaDTO otro)) {
            return false;
        }
        return Objects.equals(ordenTurnos, otro.ordenTurnos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ordenTurnos);
    }

    @Override
    public String toString() {
        return "Inicio de partida, orden de turnos: " + ordenTurnos;
    }
}
