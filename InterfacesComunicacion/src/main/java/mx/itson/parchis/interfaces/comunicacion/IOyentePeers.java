package mx.itson.parchis.interfaces.comunicacion;

/** Quien quiera enterarse de que un peer se fue de la red implementa esta interfaz (Observer). */
public interface IOyentePeers {

    /**
     * Un peer se fue: cerro la aplicacion o se perdio la conexion con el.
     *
     * @param idPeer id del peer que se fue (el mismo que viaja como origen de sus eventos)
     */
    void peerSalio(String idPeer);
}
