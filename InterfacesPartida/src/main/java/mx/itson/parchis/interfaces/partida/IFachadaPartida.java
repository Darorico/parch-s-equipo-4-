package mx.itson.parchis.interfaces.partida;

import mx.itson.parchis.dtos.EstadoPartidaDTO;

public interface IFachadaPartida {

    EstadoPartidaDTO obtenerEstado();

    void lanzarDado() throws PartidaException;

    void moverFicha(int numeroFicha) throws PartidaException;
}
