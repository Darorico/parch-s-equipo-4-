package mx.itson.parchis.p2p;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Nodo de la red P2P. No hay servidor central: cada peer escucha conexiones
 * entrantes y, a la vez, se puede conectar a otros peers. Un mensaje se
 * difunde a todos los peers conectados.
 */
public class Peer {

    /**
     * Primer mensaje de cada conexion: le dice al otro lado como se llama este peer.
     * Asi, cuando la conexion se cae, se sabe que peer se fue (CU-04). No se entrega a los receptores.
     */
    static final String SALUDO = "P2P;HOLA";

    private final String nombre;
    private final int puerto;
    private final List<IReceptorMensajes> receptores = new CopyOnWriteArrayList<>();
    private final List<Conexion> conexiones = new CopyOnWriteArrayList<>();
    private ServerSocket servidor;
    /** true desde que se llama a detener(): ya no se avisa que los demas se fueron. */
    private volatile boolean detenido;

    public Peer(String nombre, int puerto, IReceptorMensajes receptor) {
        this.nombre = nombre;
        this.puerto = puerto;
        this.receptores.add(receptor);
    }

    public void agregarReceptor(IReceptorMensajes receptor) {
        receptores.add(receptor);
    }

    /** Empieza a escuchar conexiones de otros peers. */
    public void iniciar() throws IOException {
        servidor = new ServerSocket(puerto);
        Thread hilo = new Thread(this::aceptarConexiones, "p2p-escucha");
        hilo.setDaemon(true);
        hilo.start();
    }

    /** Se conecta a otro peer que ya está escuchando. */
    public void conectar(String host, int puertoRemoto) throws IOException {
        agregar(new Socket(host, puertoRemoto));
    }

    /** Envía un mensaje a todos los peers conectados. */
    public void difundir(String contenido) {
        String linea = new Mensaje(nombre, contenido).aLinea();
        for (Conexion c : conexiones) {
            c.enviar(linea);
        }
    }

    /**
     * Envia un mensaje solo al peer de esa conexion (por ejemplo, el historial al que se acaba de conectar).
     *
     * @param direccion la que se recibio en peerConectado
     */
    public void enviar(String direccion, String contenido) {
        String linea = new Mensaje(nombre, contenido).aLinea();
        for (Conexion c : conexiones) {
            if (c.direccion.equals(direccion)) {
                c.enviar(linea);
            }
        }
    }

    public String getNombre() {
        return nombre;
    }

    public int getNumeroPeers() {
        return conexiones.size();
    }

    /**
     * Puerto en el que escucha este peer. Si se creó con el puerto 0, aquí sale
     * el puerto libre que eligió el sistema operativo (útil en las pruebas).
     */
    public int getPuerto() {
        return servidor != null ? servidor.getLocalPort() : puerto;
    }

    /** Cierra todas las conexiones. */
    public void detener() {
        detenido = true;
        for (Conexion c : conexiones) {
            c.cerrar();
        }
        try {
            if (servidor != null) {
                servidor.close();
            }
        } catch (IOException ignorada) {
            // ya estaba cerrado
        }
    }

    private void aceptarConexiones() {
        while (!servidor.isClosed()) {
            try {
                agregar(servidor.accept());
            } catch (IOException e) {
                // el servidor se cerró con detener()
            }
        }
    }

    private void agregar(Socket socket) throws IOException {
        Conexion conexion = new Conexion(socket);
        conexiones.add(conexion);
        conexion.enviar(new Mensaje(nombre, SALUDO).aLinea());
        receptores.forEach(r -> r.peerConectado(conexion.direccion));
        Thread hilo = new Thread(conexion::leer, "p2p-" + conexion.direccion);
        hilo.setDaemon(true);
        hilo.start();
    }

    /** Una conexión con otro peer: una "tubería" de líneas de texto en cada sentido. */
    private class Conexion {

        private final Socket socket;
        private final PrintWriter salida;
        private final BufferedReader entrada;
        private final String direccion;
        /** Nombre del peer del otro lado; se conoce cuando llega su saludo. */
        private volatile String nombreRemoto;

        Conexion(Socket socket) throws IOException {
            this.socket = socket;
            this.direccion = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
            this.salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            this.entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        }

        void leer() {
            try {
                String linea;
                while ((linea = entrada.readLine()) != null) {
                    Mensaje mensaje = Mensaje.deLinea(linea);
                    if (SALUDO.equals(mensaje.getContenido())) {
                        nombreRemoto = mensaje.getRemitente();
                        continue;
                    }
                    receptores.forEach(r -> r.mensajeRecibido(mensaje));
                }
            } catch (IOException e) {
                // el otro peer se fue
            } finally {
                cerrar();
            }
        }

        void enviar(String linea) {
            salida.println(linea);
        }

        void cerrar() {
            if (conexiones.remove(this)) {
                try {
                    socket.close();
                } catch (IOException ignorada) {
                    // ya estaba cerrado
                }
                receptores.forEach(r -> r.peerDesconectado(direccion));
                String quien = nombreRemoto;
                boolean sigueConectado = quien != null
                        && conexiones.stream().anyMatch(c -> quien.equals(c.nombreRemoto));
                if (!detenido && quien != null && !sigueConectado) {
                    receptores.forEach(r -> r.peerSalio(quien));
                }
            }
        }
    }
}
