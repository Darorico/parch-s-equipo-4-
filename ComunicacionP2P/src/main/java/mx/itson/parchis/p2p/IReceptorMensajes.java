package mx.itson.parchis.p2p;

/**
 * Quien quiera enterarse de lo que llega por la red implementa esta interfaz (Observer).
 */
public interface IReceptorMensajes {

    /** Llegó un mensaje de otro peer. */
    void mensajeRecibido(Mensaje mensaje);

    /** Un peer se conectó (direccion = IP:puerto). */
    void peerConectado(String direccion);

    /** Un peer se desconectó (direccion = IP:puerto). */
    void peerDesconectado(String direccion);

    /**
     * CU-04: ya no queda ninguna conexion directa con el peer de ese nombre (cerro la aplicacion
     * o se perdio la red). No se avisa cuando es este peer el que se detiene.
     *
     * @param nombre nombre del peer que se fue (el que viaja como remitente de sus mensajes)
     */
    default void peerSalio(String nombre) {
    }
}
