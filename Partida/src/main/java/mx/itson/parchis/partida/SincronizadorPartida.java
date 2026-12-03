package mx.itson.parchis.partida;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mx.itson.parchis.p2p.IReceptorMensajes;
import mx.itson.parchis.p2p.Mensaje;
import mx.itson.parchis.p2p.Peer;

final class SincronizadorPartida implements IReceptorMensajes {

    private final FachadaPartida fachada;
    private final Peer peer;
    private final Map<Integer, String> conocidos = new ConcurrentHashMap<>();

    SincronizadorPartida(FachadaPartida fachada, Peer peer) {
        this.fachada = fachada;
        this.peer = peer;
    }

    void iniciar() {
        peer.agregarReceptor(this);
        peer.difundir(EventoPartida.PEDIR_EVENTOS);
    }

    void difundir(EventoPartida evento) {
        String texto = evento.aTexto();
        conocidos.put(evento.numero(), texto);
        peer.difundir(texto);
    }

    @Override
    public void mensajeRecibido(Mensaje mensaje) {
        String contenido = mensaje.getContenido();
        if (EventoPartida.PEDIR_EVENTOS.equals(contenido)) {
            reenviarTodo();
            return;
        }
        EventoPartida evento = EventoPartida.deTexto(contenido);
        if (evento != null && conocidos.putIfAbsent(evento.numero(), contenido) == null) {
            peer.difundir(contenido);
            fachada.recibir(evento);
        }
    }

    @Override
    public void peerConectado(String direccion) {
        reenviarTodo();
    }

    @Override
    public void peerDesconectado(String direccion) {
    }

    private void reenviarTodo() {
        conocidos.values().forEach(peer::difundir);
    }
}
