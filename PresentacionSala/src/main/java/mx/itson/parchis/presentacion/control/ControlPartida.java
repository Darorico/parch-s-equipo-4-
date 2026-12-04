package mx.itson.parchis.presentacion.control;

import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;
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

    /** CU-04: el jugador de esta computadora abandona la partida. */
    public void abandonarPartida() {
        fachada.abandonarPartida();
    }

    /** CU-05: estadisticas del jugador de ese color, o null si todavia no llegan. */
    public EstadisticasDTO obtenerEstadisticas(ColorFicha color) {
        return fachada.obtenerEstadisticas(color);
    }
}
