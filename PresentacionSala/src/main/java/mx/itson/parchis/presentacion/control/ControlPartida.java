package mx.itson.parchis.presentacion.control;

import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.interfaces.partida.PartidaException;

public class ControlPartida {

    private final IFachadaPartida fachada;

    public ControlPartida(IFachadaPartida fachada) {
        this.fachada = fachada;
    }

    public EstadoPartidaDTO obtenerEstado() {
        return fachada.obtenerEstado();
    }

    public void lanzarDado() throws PartidaException {
        fachada.lanzarDado();
    }

    public void moverFicha(int numeroFicha) throws PartidaException {
        fachada.moverFicha(numeroFicha);
    }
}
