package mx.itson.parchis.fabricarsala;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import mx.itson.parchis.interfaces.comunicacion.IFachadaComunicacion;
import mx.itson.parchis.p2p.FachadaComunicacion;

/**
 * Crea el subsistema de comunicacion (estilo P2P). Es la unica clase que conoce su
 * implementacion con sockets; Sala y Partida solo reciben IFachadaComunicacion.
 *
 * La red se configura con opciones de la maquina virtual:
 * <pre>
 *   PC 1: -Dparchis.puerto=5000
 *   PC 2: -Dparchis.puerto=5000 -Dparchis.peers=IP_DE_LA_PC_1:5000
 * </pre>
 */
public final class FabricaComunicacion {

    /** Puerto donde escucha este peer, por ejemplo -Dparchis.puerto=5000. Sin el no hay red. */
    public static final String PROPIEDAD_PUERTO = "parchis.puerto";
    /** Otros peers separados por coma, por ejemplo -Dparchis.peers=192.168.1.10:5000. */
    public static final String PROPIEDAD_PEERS = "parchis.peers";

    private FabricaComunicacion() {
    }

    /**
     * @return la comunicacion con los demas peers, o null si no se indico puerto (sin red)
     * @throws IllegalArgumentException si el puerto no es un numero
     * @throws IllegalStateException si no se pudo abrir el puerto
     */
    public static IFachadaComunicacion crearDesdePropiedades() {
        String puerto = System.getProperty(PROPIEDAD_PUERTO, "").trim();
        if (puerto.isEmpty()) {
            return null;
        }
        List<String> peers = Arrays.stream(System.getProperty(PROPIEDAD_PEERS, "").split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        try {
            return crear(Integer.parseInt(puerto), peers);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Puerto invalido en " + PROPIEDAD_PUERTO + ": " + puerto, e);
        }
    }

    /**
     * @param puerto puerto donde escucha este peer (0 = uno libre)
     * @param peers otros peers, con el formato ip:puerto
     * @throws IllegalStateException si no se pudo abrir el puerto
     */
    public static IFachadaComunicacion crear(int puerto, List<String> peers) {
        try {
            return new FachadaComunicacion(puerto, peers);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir el puerto " + puerto
                    + " (puede que otra instancia ya lo este usando)", e);
        }
    }
}
