package mx.itson.parchis.interfaces.comunicacion;

/**
 * Fachada del subsistema de comunicacion entre computadoras (estilo P2P).
 *
 * Todos los eventos del juego (registro, listo, inicio, tiradas, movimientos y abandonos)
 * pasan por aqui. Los demas subsistemas no saben de sockets ni de peers: solo publican
 * eventos de un tipo y se suscriben a los tipos que les interesan.
 *
 * Lo que garantiza la implementacion:
 * <ul>
 *   <li>Un evento publicado llega a todos los peers, aunque no esten conectados directamente
 *       (cada peer reenvia los eventos nuevos).</li>
 *   <li>Cada evento se entrega una sola vez a cada suscriptor, aunque llegue repetido.</li>
 *   <li>Quien se suscribe tarde, o el peer que se conecta tarde, recibe los eventos que ya habian
 *       pasado (historial).</li>
 *   <li>Los eventos que publica este peer no se le entregan a el mismo: quien publica ya lo aplico.</li>
 * </ul>
 *
 * IMPORTANTE: no cambiar esta interfaz sin avisar al equipo y actualizar StarUML.
 */
public interface IFachadaComunicacion {

    /** Identificador de este peer en la red. Es distinto en cada computadora y en cada ejecucion. */
    String getId();

    /**
     * Manda un evento nuevo a todos los peers.
     *
     * @param tipo tipo del evento (sin ";"), por ejemplo SALA_REGISTRO
     * @param datos contenido del evento en una sola linea
     */
    void publicar(String tipo, String datos);

    /**
     * Recibe los eventos de un tipo que lleguen de otros peers, incluidos los que llegaron antes
     * de suscribirse.
     */
    void suscribir(String tipo, IOyenteEventos oyente);

    /**
     * Se entera cuando un peer se va de la red (cerro la aplicacion o perdio la conexion).
     * Tambien avisa de los que ya se habian ido antes de llamar a este metodo.
     */
    void agregarOyentePeers(IOyentePeers oyente);

    /** Cierra las conexiones con los demas peers. */
    void detener();
}
