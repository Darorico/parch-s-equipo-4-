package mx.itson.parchis.partida;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.logging.Logger;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.FichaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.interfaces.partida.PartidaException;

/**
 * Cada computadora tiene su propia partida. Cada tirada y cada movimiento es un evento numerado
 * que se manda a los demás peers; todos aplican los eventos en el mismo orden y ven el mismo tablero.
 *
 * <h2>CU-04 Abandonar partida</h2>
 * Un jugador sale de la partida cuando presiona "Abandonar" o cuando su computadora se desconecta.
 * En los dos casos primero hay una <b>solicitud de abandono</b> (de el mismo, o de quien noto que se
 * desconecto). La solicitud no cambia el tablero: para que todos quiten las fichas en el mismo
 * momento de la partida, el abandono se vuelve un evento numerado mas (ABANDONO), y ese evento lo
 * crea el jugador que lleva el turno, igual que sus tiradas. Si el que lleva el turno es justo el que
 * se va, lo crea el siguiente jugador que sigue en la partida.
 */
public class FachadaPartida implements IFachadaPartida {

    private static final Logger LOG = Logger.getLogger(FachadaPartida.class.getName());

    private final List<JugadorDTO> jugadores;
    private final ColorFicha miColor;
    private final Partida partida;
    private final IntSupplier dado;
    private final Map<Integer, EventoPartida> pendientes = new HashMap<>();
    /** CU-04: jugadores que pidieron salir (o se desconectaron) y todavia no se aplica su abandono. */
    private final Set<ColorFicha> solicitudesAbandono = EnumSet.noneOf(ColorFicha.class);
    /** CU-04: computadora (id del peer) de cada jugador, para saber de quien es una desconexion. */
    private final Map<ColorFicha, String> peerDeJugador = new HashMap<>();
    private int aplicados;
    private int ultimoValor;
    private String mensaje;
    private boolean abandone;
    private SincronizadorPartida red;

    public FachadaPartida(List<JugadorDTO> ordenTurnos, ColorFicha miColor) {
        this(ordenTurnos, miColor, new Dado()::lanzar);
    }

    FachadaPartida(List<JugadorDTO> ordenTurnos, ColorFicha miColor, IntSupplier dado) {
        this.jugadores = List.copyOf(ordenTurnos);
        this.miColor = miColor;
        this.dado = dado;
        this.partida = new Partida(jugadores.stream().map(JugadorDTO::getColor).toList());
        this.mensaje = "Empieza " + nombre(partida.getJugadorEnTurno());
    }

    /** Conecta la partida con los demas peers usando el subsistema de comunicacion. */
    public synchronized void conectarRed(IFachadaComunicacion comunicacion) {
        peerDeJugador.put(miColor, comunicacion.getId());
        red = new SincronizadorPartida(this, comunicacion, miColor);
        red.iniciar();
    }

    @Override
    public synchronized EstadoPartidaDTO obtenerEstado() {
        boolean miTurno = !abandone && !partida.terminada() && partida.getJugadorEnTurno() == miColor;
        List<Integer> movibles = miTurno
                ? partida.fichasQueSePuedenMover().stream().map(Ficha::getNumero).toList()
                : List.of();
        List<FichaDTO> fichas = partida.getTablero().getFichas().stream().map(FachadaPartida::aDTO).toList();
        List<ColorFicha> abandonaron = new ArrayList<>(partida.getAbandonaron());
        if (abandone && !abandonaron.contains(miColor)) {
            abandonaron.add(miColor);
        }
        return new EstadoPartidaDTO(jugadores, miColor, partida.getJugadorEnTurno(), ultimoValor,
                miTurno && partida.esperandoTirada(), movibles, fichas, partida.getGanador(), mensaje,
                abandonaron);
    }

    @Override
    public synchronized void lanzarDado() throws PartidaException {
        validarMiTurno();
        if (!partida.esperandoTirada()) {
            throw new PartidaException("Primero mueve una ficha.");
        }
        registrar(new EventoPartida(aplicados, EventoPartida.DADO, miColor, dado.getAsInt()));
    }

    @Override
    public synchronized void moverFicha(int numeroFicha) throws PartidaException {
        validarMiTurno();
        Integer valor = partida.getValorDado();
        if (valor == null) {
            throw new PartidaException("Primero lanza el dado.");
        }
        if (numeroFicha < 1 || numeroFicha > Tablero.FICHAS_POR_JUGADOR
                || !partida.getTablero().puedeMoverse(partida.getTablero().ficha(miColor, numeroFicha), valor)) {
            throw new PartidaException("La ficha " + numeroFicha + " no se puede mover con un " + valor + ".");
        }
        registrar(new EventoPartida(aplicados, EventoPartida.MOVER, miColor, numeroFicha));
    }

    @Override
    public synchronized void abandonarPartida() {
        if (abandone || partida.terminada()) {
            return;
        }
        abandone = true;
        mensaje = "Abandonaste la partida.";
        if (red != null) {
            red.publicarSalida(miColor);
        }
        solicitarAbandono(miColor);
    }

    // ---------- Lo que llega de la red ----------

    synchronized void recibir(EventoPartida evento) {
        if (evento.numero() < aplicados) {
            return;
        }
        pendientes.putIfAbsent(evento.numero(), evento);
        EventoPartida siguiente;
        while ((siguiente = pendientes.remove(aplicados)) != null) {
            aplicar(siguiente);
        }
        atenderAbandonos();
    }

    /** CU-04: otro peer avisa que el jugador de ese color salio (por su cuenta o por desconexion). */
    synchronized void solicitarAbandono(ColorFicha color) {
        if (partida.sigueJugando(color) && solicitudesAbandono.add(color)) {
            atenderAbandonos();
        }
    }

    /** CU-04: el jugador de ese color juega en la computadora con ese id. */
    synchronized void jugadorEnPeer(ColorFicha color, String idPeer) {
        peerDeJugador.put(color, idPeer);
    }

    /** CU-04: la computadora con ese id se desconecto; sus jugadores salen de la partida. */
    synchronized void peerSalio(String idPeer) {
        List<ColorFicha> suyos = peerDeJugador.entrySet().stream()
                .filter(e -> e.getValue().equals(idPeer) && e.getKey() != miColor)
                .map(Map.Entry::getKey)
                .toList();
        for (ColorFicha color : suyos) {
            if (partida.sigueJugando(color) && !solicitudesAbandono.contains(color)) {
                LOG.info(() -> nombre(color) + " se desconecto; sale de la partida.");
                // Se avisa a todos: puede haber peers que no estaban conectados directo con el.
                if (red != null) {
                    red.publicarSalida(color);
                }
                solicitarAbandono(color);
            }
        }
    }

    // ---------- Internas ----------

    private void validarMiTurno() throws PartidaException {
        if (abandone) {
            throw new PartidaException("Abandonaste la partida.");
        }
        if (partida.terminada()) {
            throw new PartidaException("La partida ya terminó.");
        }
        if (partida.getJugadorEnTurno() != miColor) {
            throw new PartidaException("Espera tu turno.");
        }
    }

    private void registrar(EventoPartida evento) {
        aplicar(evento);
        if (red != null) {
            red.difundir(evento);
        }
        atenderAbandonos();
    }

    /**
     * CU-04: si a esta computadora le toca ordenar los abandonos pendientes, crea sus eventos
     * ABANDONO (numerados, para que todos los apliquen en el mismo punto de la partida).
     */
    private void atenderAbandonos() {
        if (partida.terminada()) {
            solicitudesAbandono.clear();
            return;
        }
        solicitudesAbandono.removeIf(c -> !partida.sigueJugando(c));
        while (!abandone && !partida.terminada() && !solicitudesAbandono.isEmpty()
                && quienOrdenaLosAbandonos() == miColor) {
            ColorFicha sale = solicitudesAbandono.iterator().next();
            EventoPartida evento = new EventoPartida(aplicados, EventoPartida.ABANDONO, sale, 0);
            aplicar(evento);
            if (red != null) {
                red.difundir(evento);
            }
        }
    }

    /**
     * El jugador en turno; si el que esta en turno se esta yendo, el siguiente (en el orden de
     * los turnos) que sigue en la partida. Todas las computadoras que van al dia llegan al mismo.
     */
    private ColorFicha quienOrdenaLosAbandonos() {
        List<ColorFicha> orden = partida.getOrdenTurnos();
        int inicio = orden.indexOf(partida.getJugadorEnTurno());
        for (int i = 0; i < orden.size(); i++) {
            ColorFicha c = orden.get((inicio + i) % orden.size());
            if (partida.sigueJugando(c) && !solicitudesAbandono.contains(c)) {
                return c;
            }
        }
        return null;
    }

    private void aplicar(EventoPartida evento) {
        aplicados++;
        try {
            switch (evento.tipo()) {
                case EventoPartida.DADO -> aplicarDado(evento.color(), evento.valor());
                case EventoPartida.MOVER -> aplicarMovimiento(partida.moverFicha(evento.color(), evento.valor()));
                case EventoPartida.ABANDONO -> aplicarAbandono(evento.color());
                default -> LOG.warning(() -> "Evento desconocido " + evento);
            }
        } catch (RuntimeException e) {
            LOG.warning(() -> "Evento ignorado " + evento + ": " + e.getMessage());
        }
    }

    private void aplicarDado(ColorFicha color, int valor) {
        ultimoValor = valor;
        boolean puedeMover = !partida.lanzarDado(color, valor).isEmpty();
        if (puedeMover) {
            mensaje = nombre(color) + " sacó " + valor + ".";
        } else if (partida.getJugadorEnTurno() == color) {
            mensaje = nombre(color) + " sacó " + valor + " y no puede mover. Vuelve a tirar.";
        } else {
            mensaje = nombre(color) + " sacó " + valor + " y no puede mover.";
        }
    }

    private void aplicarMovimiento(Movimiento m) {
        String quien = nombre(m.color());
        if (m.salioDeCasa()) {
            mensaje = quien + " sacó su ficha " + m.ficha() + " de la casa";
        } else if (m.llegoAMeta()) {
            mensaje = quien + " metió su ficha " + m.ficha() + " a la meta";
        } else {
            mensaje = quien + " movió su ficha " + m.ficha();
        }
        if (m.huboCaptura()) {
            mensaje += " y mandó a su casa la ficha " + m.fichaCapturada() + " de " + nombre(m.colorCapturado());
        }
        mensaje += ".";
        if (partida.terminada()) {
            mensaje += " ¡" + quien + " ganó la partida!";
        }
    }

    private void aplicarAbandono(ColorFicha color) {
        solicitudesAbandono.remove(color);
        if (!partida.abandonar(color)) {
            return;
        }
        mensaje = color == miColor
                ? "Abandonaste la partida. Tus fichas salieron del tablero."
                : nombre(color) + " abandono la partida. Sus fichas salieron del tablero.";
        ColorFicha ganador = partida.getGanador();
        if (ganador != null) {
            mensaje += " Solo queda " + nombre(ganador) + ": gana la partida.";
        }
    }

    private String nombre(ColorFicha color) {
        return jugadores.stream()
                .filter(j -> j.getColor() == color)
                .map(JugadorDTO::getNombre)
                .findFirst()
                .orElse(color.name());
    }

    private static FichaDTO aDTO(Ficha f) {
        int casilla = f.enRecorrido() ? Tablero.casillaDelRecorrido(f.getColor(), f.getAvance()) : -1;
        return new FichaDTO(f.getColor(), f.getNumero(), f.getAvance(), casilla);
    }
}
