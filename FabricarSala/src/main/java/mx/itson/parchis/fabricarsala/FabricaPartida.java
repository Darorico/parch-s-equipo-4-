package mx.itson.parchis.fabricarsala;

import java.util.logging.Logger;
import mx.itson.parchis.bos.EstadisticasBO;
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
 *
 * CU-05: con la sala real (MySQL), la partida guarda las estadisticas del jugador en la misma base.
 * Con la sala mock no hay base de datos y la partida se juega sin estadisticas.
 */
public final class FabricaPartida {

    private static final Logger LOG = Logger.getLogger(FabricaPartida.class.getName());

    private FabricaPartida() {
    }

    public static IFachadaPartida crearFachada(IFachadaSala sala, InicioPartidaDTO inicio, JugadorDTO jugadorLocal) {
        FachadaPartida partida = new FachadaPartida(inicio.getOrdenTurnos(), jugadorLocal.getColor());
        if (sala instanceof FachadaSala real) {
            EstadisticasBO estadisticas = crearEstadisticas();
            if (estadisticas != null) {
                partida.conectarEstadisticas(estadisticas);
            }
            IFachadaComunicacion red = real.getComunicacion();
            if (red != null) {
                partida.conectarRed(red);
            }
        }
        return partida;
    }

    /** @return las estadisticas en MySQL, o null si falta config.properties (se juega sin ellas) */
    private static EstadisticasBO crearEstadisticas() {
        try {
            return new EstadisticasBO();
        } catch (IllegalStateException e) {
            LOG.warning(() -> "La partida no guardara estadisticas: " + e.getMessage());
            return null;
        }
    }
}
