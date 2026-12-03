package mx.itson.parchis.sala;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * Reglas del CU-02 Iniciar partida que no dependen de la red:
 * quien empieza (al azar) y el orden de los turnos (sentido horario).
 *
 * <h2>Sentido horario</h2>
 * Sobre el tablero las casas van rojo (arriba a la izquierda), verde (arriba a la derecha),
 * amarillo (abajo a la derecha) y azul (abajo a la izquierda). Ese es el orden de los turnos.
 *
 * <h2>Azar sin servidor (P2P)</h2>
 * Cada jugador, al confirmar "Listo", genera un numero al azar que viaja con su confirmacion.
 * La semilla es la suma de los numeros de todos los jugadores de la sala. Como todos los peers
 * conocen las mismas confirmaciones, todos calculan la misma semilla y eligen al mismo jugador,
 * y aun asi nadie puede saber de antemano quien empieza.
 */
final class ReglaInicioPartida {

    /** Colores en el orden en que pasan los turnos (sentido horario sobre el tablero). */
    static final List<ColorFicha> ORDEN_HORARIO =
            List.of(ColorFicha.ROJO, ColorFicha.VERDE, ColorFicha.AMARILLO, ColorFicha.AZUL);

    private ReglaInicioPartida() {
    }

    /**
     * Ordena a los jugadores para la partida.
     *
     * @param jugadores jugadores que van a jugar (al menos uno)
     * @param semilla numero al azar compartido por todos los peers
     * @return los jugadores en el orden de sus turnos; el primero es el que empieza
     */
    static List<Jugador> ordenDeTurnos(List<Jugador> jugadores, long semilla) {
        List<Jugador> horario = new ArrayList<>(jugadores);
        horario.sort(Comparator.comparingInt(j -> ORDEN_HORARIO.indexOf(j.getColor())));
        int inicial = (int) Math.floorMod(semilla, (long) horario.size());
        List<Jugador> orden = new ArrayList<>(horario.subList(inicial, horario.size()));
        orden.addAll(horario.subList(0, inicial));
        return List.copyOf(orden);
    }
}
