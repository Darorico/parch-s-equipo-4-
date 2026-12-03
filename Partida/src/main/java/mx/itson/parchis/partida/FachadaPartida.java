package mx.itson.parchis.partida;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.logging.Logger;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.FichaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.interfaces.partida.PartidaException;
import mx.itson.parchis.p2p.Peer;

/**
 * Cada computadora tiene su propia partida. Cada tirada y cada movimiento es un evento numerado
 * que se manda a los demás peers; todos aplican los eventos en el mismo orden y ven el mismo tablero.
 */
public class FachadaPartida implements IFachadaPartida {

    private static final Logger LOG = Logger.getLogger(FachadaPartida.class.getName());

    private final List<JugadorDTO> jugadores;
    private final ColorFicha miColor;
    private final Partida partida;
    private final IntSupplier dado;
    private final Map<Integer, EventoPartida> pendientes = new HashMap<>();
    private int aplicados;
    private int ultimoValor;
    private String mensaje;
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

    public synchronized void conectarRed(Peer peer) {
        red = new SincronizadorPartida(this, peer);
        red.iniciar();
    }

    @Override
    public synchronized EstadoPartidaDTO obtenerEstado() {
        boolean miTurno = !partida.terminada() && partida.getJugadorEnTurno() == miColor;
        List<Integer> movibles = miTurno
                ? partida.fichasQueSePuedenMover().stream().map(Ficha::getNumero).toList()
                : List.of();
        List<FichaDTO> fichas = partida.getTablero().getFichas().stream().map(FachadaPartida::aDTO).toList();
        return new EstadoPartidaDTO(jugadores, miColor, partida.getJugadorEnTurno(), ultimoValor,
                miTurno && partida.esperandoTirada(), movibles, fichas, partida.getGanador(), mensaje);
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

    synchronized void recibir(EventoPartida evento) {
        if (evento.numero() < aplicados) {
            return;
        }
        pendientes.put(evento.numero(), evento);
        EventoPartida siguiente;
        while ((siguiente = pendientes.remove(aplicados)) != null) {
            aplicar(siguiente);
        }
    }

    private void validarMiTurno() throws PartidaException {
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
    }

    private void aplicar(EventoPartida evento) {
        aplicados++;
        try {
            if (EventoPartida.DADO.equals(evento.tipo())) {
                aplicarDado(evento.color(), evento.valor());
            } else {
                aplicarMovimiento(partida.moverFicha(evento.color(), evento.valor()));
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
