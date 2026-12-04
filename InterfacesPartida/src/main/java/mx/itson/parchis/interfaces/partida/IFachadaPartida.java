package mx.itson.parchis.interfaces.partida;

import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.EstadisticasDTO;

public interface IFachadaPartida {

    EstadoPartidaDTO obtenerEstado();

    void lanzarDado() throws PartidaException;

    void moverFicha(int numeroFicha) throws PartidaException;

    /**
     * CU-04 Abandonar partida: el jugador de esta computadora sale de la partida.
     * Sus fichas se quitan del tablero en todas las computadoras y su turno se salta.
     * Si solo queda un jugador, ese jugador gana. Abandonar dos veces, o cuando la partida
     * ya termino, no hace nada.
     */
    void abandonarPartida();

    /**
     * CU-05 Terminar partida: estadisticas del jugador de ese color (partidas jugadas, ganadas y
     * abandonadas). Cada computadora guarda en su base las de su propio jugador cuando la partida
     * termina (o cuando abandona) y se las manda a las demas.
     *
     * @return sus estadisticas ya con esta partida, o null si todavia no llegan (o no hay base de datos)
     */
    EstadisticasDTO obtenerEstadisticas(ColorFicha color);
}
