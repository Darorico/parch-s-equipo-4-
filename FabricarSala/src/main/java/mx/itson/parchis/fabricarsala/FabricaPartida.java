package mx.itson.parchis.fabricarsala;

import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.partida.FachadaPartida;
import mx.itson.parchis.sala.FachadaSala;

public final class FabricaPartida {

    private FabricaPartida() {
    }

    public static IFachadaPartida crearFachada(IFachadaSala sala, InicioPartidaDTO inicio, JugadorDTO jugadorLocal) {
        FachadaPartida partida = new FachadaPartida(inicio.getOrdenTurnos(), jugadorLocal.getColor());
        if (sala instanceof FachadaSala real && real.getPeer() != null) {
            partida.conectarRed(real.getPeer());
        }
        return partida;
    }
}
