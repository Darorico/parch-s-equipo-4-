package mx.itson.parchis.partida;

import java.util.logging.Logger;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.interfaces.comunicacion.Evento;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.interfaces.comunicacion.IOyenteEventos;
import mx.itson.parchis.interfaces.comunicacion.IOyentePeers;

/**
 * Une la partida con el subsistema de comunicacion (estilo P2P).
 *
 * Tipos de evento de la partida:
 * <ul>
 *   <li>PARTIDA: tiradas, movimientos y abandonos, numerados (EventoPartida).</li>
 *   <li>PARTIDA_JUGADOR: "el jugador de este color esta en mi computadora". Sirve para saber
 *       de quien es una desconexion (CU-04).</li>
 *   <li>PARTIDA_SALIR: solicitud de abandono de un jugador (CU-04). La manda el que abandona,
 *       o quien noto que su computadora se desconecto.</li>
 *   <li>PARTIDA_ESTADISTICAS: estadisticas de un jugador ya con la partida que termino (CU-05).
 *       Cada computadora guarda las de su jugador en su base y las manda a las demas.</li>
 * </ul>
 * El reenvio, los repetidos y lo que ya se jugo antes de abrir el tablero los resuelve
 * IFachadaComunicacion.
 */
final class SincronizadorPartida implements IOyenteEventos, IOyentePeers {

    private static final Logger LOG = Logger.getLogger(SincronizadorPartida.class.getName());

    static final String EVENTO = "PARTIDA";
    static final String JUGADOR = "PARTIDA_JUGADOR";
    static final String SALIR = "PARTIDA_SALIR";
    static final String ESTADISTICAS = "PARTIDA_ESTADISTICAS";

    private final FachadaPartida fachada;
    private final IFachadaComunicacion red;
    private final ColorFicha miColor;

    SincronizadorPartida(FachadaPartida fachada, IFachadaComunicacion red, ColorFicha miColor) {
        this.fachada = fachada;
        this.red = red;
        this.miColor = miColor;
    }

    void iniciar() {
        red.publicar(JUGADOR, miColor.name());
        // Primero quien es quien, despues las salidas y al final las jugadas.
        red.suscribir(JUGADOR, this);
        red.suscribir(SALIR, this);
        red.suscribir(EVENTO, this);
        red.suscribir(ESTADISTICAS, this);
        red.agregarOyentePeers(this);
    }

    void difundir(EventoPartida evento) {
        red.publicar(EVENTO, evento.aTexto());
    }

    /** CU-04: avisa a todos que el jugador de ese color sale de la partida. */
    void publicarSalida(ColorFicha color) {
        red.publicar(SALIR, color.name());
    }

    /** CU-05: manda a todos las estadisticas del jugador de esta computadora. */
    void publicarEstadisticas(EstadisticasRed estadisticas) {
        red.publicar(ESTADISTICAS, estadisticas.aTexto());
    }

    @Override
    public void eventoRecibido(Evento evento) {
        switch (evento.tipo()) {
            case EVENTO -> {
                EventoPartida e = EventoPartida.deTexto(evento.datos());
                if (e != null) {
                    fachada.recibir(e);
                }
            }
            case JUGADOR -> {
                ColorFicha color = color(evento.datos());
                if (color != null) {
                    fachada.jugadorEnPeer(color, evento.origen());
                }
            }
            case SALIR -> {
                ColorFicha color = color(evento.datos());
                if (color != null) {
                    fachada.solicitarAbandono(color);
                }
            }
            case ESTADISTICAS -> {
                EstadisticasRed e = EstadisticasRed.deTexto(evento.datos());
                if (e != null) {
                    fachada.estadisticasRecibidas(e);
                }
            }
            default -> LOG.fine(() -> "Evento ignorado: " + evento);
        }
    }

    @Override
    public void peerSalio(String idPeer) {
        fachada.peerSalio(idPeer);
    }

    private static ColorFicha color(String texto) {
        try {
            return ColorFicha.valueOf(texto);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }
}
