package mx.itson.parchis.p2p;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.itson.parchis.interfaces.comunicacion.Evento;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.interfaces.comunicacion.IOyenteEventos;
import mx.itson.parchis.interfaces.comunicacion.IOyentePeers;

/**
 * Implementacion del subsistema de comunicacion con sockets (estilo P2P).
 *
 * Antes cada subsistema (Sala y Partida) hablaba con el Peer por su cuenta y repetia la misma
 * logica: reenviar, ignorar repetidos y mandar lo ya conocido al que llega tarde. Ahora esa logica
 * vive solo aqui y sirve para todos los eventos del juego.
 *
 * <ul>
 *   <li><b>Id de evento:</b> cada evento lleva el id del peer que lo publico y un numero de secuencia;
 *       con eso cada peer reconoce los que ya conoce.</li>
 *   <li><b>Reenvio:</b> un evento nuevo de otro peer se reenvia a todos, asi llega aunque los peers
 *       no esten conectados directamente.</li>
 *   <li><b>Historial:</b> se guardan todos los eventos. Al peer que se conecta se le manda el historial,
 *       y quien se suscribe tarde a un tipo recibe los que ya habian llegado.</li>
 *   <li><b>Salidas (CU-04):</b> cuando se cae la ultima conexion con un peer, se avisa a los
 *       IOyentePeers con su id.</li>
 * </ul>
 *
 * En la red cada evento es una linea: {@code EVENTO;origen;secuencia;tipo;datos}.
 */
public class FachadaComunicacion implements IFachadaComunicacion, IReceptorMensajes {

    private static final Logger LOG = Logger.getLogger(FachadaComunicacion.class.getName());
    private static final String PREFIJO = "EVENTO";
    private static final String SEPARADOR = ";";

    private final String id;
    private final Peer peer;
    private final Object candado = new Object();
    /** Todos los eventos conocidos (propios y de otros), en el orden en que se conocieron. */
    private final Map<String, Evento> historial = new LinkedHashMap<>();
    private final Map<String, List<IOyenteEventos>> oyentes = new LinkedHashMap<>();
    private final List<IOyentePeers> oyentesPeers = new CopyOnWriteArrayList<>();
    /** Peers que ya se fueron (para avisar tambien a quien se registre tarde). */
    private final Set<String> salieron = new LinkedHashSet<>();
    private long secuencia;

    /**
     * Abre el puerto y se conecta a los peers indicados, con un id nuevo.
     *
     * @param puerto puerto donde escucha este peer (0 = uno libre)
     * @param direcciones otros peers, con el formato ip:puerto
     * @throws IOException si no se pudo abrir el puerto
     */
    public FachadaComunicacion(int puerto, List<String> direcciones) throws IOException {
        this(UUID.randomUUID().toString().substring(0, 8), puerto, direcciones);
    }

    public FachadaComunicacion(String id, int puerto, List<String> direcciones) throws IOException {
        if (id == null || id.isBlank() || id.contains(SEPARADOR) || id.contains("|")) {
            throw new IllegalArgumentException("Id de peer invalido: " + id);
        }
        this.id = id;
        this.peer = new Peer(id, puerto, this);
        peer.iniciar();
        LOG.info(() -> "Peer " + id + " escuchando en el puerto " + peer.getPuerto());
        for (String direccion : direcciones) {
            conectar(direccion);
        }
    }

    /**
     * Se conecta a otro peer. Si todavia no esta corriendo no es error: cuando arranque,
     * el se conectara a este (si lo tiene en su lista).
     */
    public void conectar(String direccion) {
        int i = direccion.lastIndexOf(':');
        if (i <= 0) {
            LOG.warning(() -> "Direccion de peer invalida (se esperaba ip:puerto): " + direccion);
            return;
        }
        try {
            peer.conectar(direccion.substring(0, i).trim(), Integer.parseInt(direccion.substring(i + 1).trim()));
        } catch (IOException | NumberFormatException e) {
            LOG.log(Level.WARNING, "No se pudo conectar con " + direccion
                    + "; se conectara cuando ese peer arranque.", e);
        }
    }

    @Override
    public String getId() {
        return id;
    }

    /** Puerto donde escucha este peer (si se pidio el 0, el que eligio el sistema). */
    public int getPuerto() {
        return peer.getPuerto();
    }

    public int getNumeroPeers() {
        return peer.getNumeroPeers();
    }

    @Override
    public void publicar(String tipo, String datos) {
        if (tipo == null || tipo.isBlank() || tipo.contains(SEPARADOR)) {
            throw new IllegalArgumentException("Tipo de evento invalido: " + tipo);
        }
        String linea;
        synchronized (candado) {
            String idEvento = id + SEPARADOR + secuencia++;
            historial.put(idEvento, new Evento(tipo, datos, id));
            linea = PREFIJO + SEPARADOR + idEvento + SEPARADOR + tipo + SEPARADOR + datos;
        }
        peer.difundir(linea);
    }

    @Override
    public void suscribir(String tipo, IOyenteEventos oyente) {
        List<Evento> anteriores = new ArrayList<>();
        synchronized (candado) {
            oyentes.computeIfAbsent(tipo, t -> new CopyOnWriteArrayList<>()).add(oyente);
            for (Evento e : historial.values()) {
                if (e.tipo().equals(tipo) && !e.origen().equals(id)) {
                    anteriores.add(e);
                }
            }
        }
        // Se entregan fuera del candado: el oyente puede publicar o tardarse sin trabar la red.
        anteriores.forEach(oyente::eventoRecibido);
    }

    @Override
    public void agregarOyentePeers(IOyentePeers oyente) {
        List<String> yaSalieron;
        synchronized (candado) {
            oyentesPeers.add(oyente);
            yaSalieron = List.copyOf(salieron);
        }
        yaSalieron.forEach(oyente::peerSalio);
    }

    @Override
    public void detener() {
        peer.detener();
    }

    // ---------- IReceptorMensajes: lo que llega del Peer ----------

    @Override
    public void mensajeRecibido(Mensaje mensaje) {
        String[] partes = mensaje.getContenido().split(SEPARADOR, 5);
        if (partes.length != 5 || !PREFIJO.equals(partes[0]) || partes[1].isBlank() || partes[3].isBlank()) {
            LOG.fine(() -> "Mensaje ignorado: " + mensaje);
            return;
        }
        String origen = partes[1];
        String idEvento = origen + SEPARADOR + partes[2];
        Evento evento = new Evento(partes[3], partes[4], origen);
        List<IOyenteEventos> destino;
        synchronized (candado) {
            if (origen.equals(id) || historial.containsKey(idEvento)) {
                return; // propio o repetido
            }
            historial.put(idEvento, evento);
            destino = List.copyOf(oyentes.getOrDefault(evento.tipo(), List.of()));
        }
        // Es nuevo: se reenvia para que llegue a todos y se entrega a quien lo espera.
        peer.difundir(mensaje.getContenido());
        for (IOyenteEventos o : destino) {
            try {
                o.eventoRecibido(evento);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Error al aplicar el evento " + evento, e);
            }
        }
    }

    @Override
    public void peerConectado(String direccion) {
        LOG.info(() -> "Peer conectado: " + direccion);
        List<String> lineas = new ArrayList<>();
        synchronized (candado) {
            historial.forEach((idEvento, e) -> lineas.add(
                    PREFIJO + SEPARADOR + idEvento + SEPARADOR + e.tipo() + SEPARADOR + e.datos()));
        }
        // Al recien llegado se le pasa todo lo que ya paso; lo que ya conozca lo ignora.
        lineas.forEach(l -> peer.enviar(direccion, l));
    }

    @Override
    public void peerDesconectado(String direccion) {
        LOG.info(() -> "Peer desconectado: " + direccion);
    }

    @Override
    public void peerSalio(String nombre) {
        synchronized (candado) {
            if (!salieron.add(nombre)) {
                return;
            }
        }
        LOG.info(() -> "El peer " + nombre + " salio de la red");
        oyentesPeers.forEach(o -> o.peerSalio(nombre));
    }
}
