package mx.itson.parchis.sala;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import mx.itson.parchis.interfaces.comunicacion.Evento;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.interfaces.comunicacion.IOyenteEventos;

/**
 * Une el subsistema Sala con el subsistema de comunicacion (estilo P2P).
 *
 * <ul>
 *   <li>Cuando un jugador se registra en este peer, su registro se publica a los demas.</li>
 *   <li>Cuando llega un registro de otro peer, se aplica a la sala local.</li>
 *   <li>CU-02: igual viajan las confirmaciones "Listo" y el aviso de que la partida inicio,
 *       asi todos los peers arrancan la misma partida.</li>
 * </ul>
 *
 * El reenvio, los repetidos y el historial para el que llega tarde ya no se hacen aqui:
 * los resuelve IFachadaComunicacion para todos los eventos. Aun asi, cada registro y cada
 * confirmacion se aplica una sola vez aunque llegue en dos eventos distintos.
 * Es interna del subsistema: la presentacion no sabe que existe.
 */
final class SincronizadorSala implements IOyenteEventos {

    private static final Logger LOG = Logger.getLogger(SincronizadorSala.class.getName());

    /** Tipos de evento de la sala. */
    static final String REGISTRO = "SALA_REGISTRO";
    static final String LISTO = "SALA_LISTO";
    static final String INICIO = "SALA_INICIO";

    private final FachadaSala fachada;
    private final IFachadaComunicacion red;
    /** Todos los registros que este peer ya conoce (propios y recibidos). */
    private final Set<RegistroRed> conocidos = ConcurrentHashMap.newKeySet();
    /** CU-02: confirmaciones "Listo" que este peer ya conoce (propias y recibidas). */
    private final Set<ListoRed> listosConocidos = ConcurrentHashMap.newKeySet();
    /** CU-02: aviso de inicio de la partida, cuando ya se conoce. */
    private final AtomicReference<InicioRed> inicioConocido = new AtomicReference<>();

    SincronizadorSala(FachadaSala fachada, IFachadaComunicacion red) {
        this.fachada = fachada;
        this.red = red;
    }

    /**
     * Publica lo que ya habia en la sala antes de conectarse y empieza a escuchar a los demas.
     */
    void iniciar(List<Jugador> solicitudes, Map<String, Integer> listos) {
        for (Jugador j : solicitudes) {
            difundirLocal(j);
        }
        listos.forEach((nombre, numero) -> difundirListo(new ListoRed(nombre, numero)));
        red.suscribir(REGISTRO, this);
        red.suscribir(LISTO, this);
        red.suscribir(INICIO, this);
    }

    /** Publica a los demas peers un jugador que se acaba de registrar aqui. */
    void difundirLocal(Jugador jugador) {
        RegistroRed registro = RegistroRed.de(jugador);
        if (conocidos.add(registro)) {
            red.publicar(REGISTRO, registro.aTexto());
        }
    }

    /** CU-02: publica la confirmacion "Listo" de un jugador de aqui. */
    void difundirListo(ListoRed listo) {
        if (listosConocidos.add(listo)) {
            red.publicar(LISTO, listo.aTexto());
        }
    }

    /** CU-02: avisa a los demas peers que la partida inicio y con que orden de turnos. */
    void difundirInicio(InicioRed inicio) {
        if (inicioConocido.compareAndSet(null, inicio)) {
            red.publicar(INICIO, inicio.aTexto());
        }
    }

    IFachadaComunicacion getRed() {
        return red;
    }

    void detener() {
        red.detener();
    }

    // ---------- IOyenteEventos: lo que llega de la red ----------

    @Override
    public void eventoRecibido(Evento evento) {
        switch (evento.tipo()) {
            case REGISTRO -> {
                RegistroRed registro = RegistroRed.deTexto(evento.datos());
                if (registro != null && conocidos.add(registro)) {
                    fachada.aplicarRegistroRemoto(registro);
                }
            }
            case LISTO -> {
                ListoRed listo = ListoRed.deTexto(evento.datos());
                if (listo != null && listosConocidos.add(listo)) {
                    fachada.aplicarListoRemoto(listo);
                }
            }
            case INICIO -> {
                InicioRed inicio = InicioRed.deTexto(evento.datos());
                if (inicio != null) {
                    // Si este peer aun no iniciaba, se queda con el inicio del aviso.
                    inicioConocido.compareAndSet(null, inicio);
                    fachada.aplicarInicioRemoto(inicio);
                }
            }
            default -> LOG.fine(() -> "Evento ignorado: " + evento);
        }
    }
}
