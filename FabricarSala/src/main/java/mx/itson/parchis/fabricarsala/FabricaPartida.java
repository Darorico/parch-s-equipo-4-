package mx.itson.parchis.fabricarsala;

import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.partida.FachadaPartida;
import mx.itson.parchis.sala.FachadaSala;

/**
 * Crea la fachada de la partida. Si la sala esta en red, la partida usa el mismo
 * subsistema de comunicacion (los mismos peers) que la sala.
 */
public final class FabricaPartida {

    private FabricaPartida() {
    }

    public static IFachadaPartida crearFachada(IFachadaSala sala, InicioPartidaDTO inicio, JugadorDTO jugadorLocal) {
        FachadaPartida partida = new FachadaPartida(inicio.getOrdenTurnos(), jugadorLocal.getColor());
        if (sala instanceof FachadaSala real) {
            IFachadaComunicacion red = real.getComunicacion();
            if (red != null) {
                partida.conectarRed(red);
            }
        }
        return partida;
    }
}
