package mx.itson.parchis.interfaces.partida;

import mx.itson.parchis.dtos.EstadoPartidaDTO;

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
}
