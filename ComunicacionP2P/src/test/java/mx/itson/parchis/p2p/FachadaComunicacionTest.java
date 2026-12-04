package mx.itson.parchis.p2p;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import mx.itson.parchis.interfaces.comunicacion.Evento;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del subsistema de comunicacion: varias FachadaComunicacion conectadas por sockets
 * en esta misma computadora, cada una en un puerto libre.
 */
class FachadaComunicacionTest {

    private static final long ESPERA_MS = 3000;

    private final List<FachadaComunicacion> redes = new ArrayList<>();

    @AfterEach
    void cerrar() {
        redes.forEach(FachadaComunicacion::detener);
    }

    @Test
    void elEventoLlegaAlSuscriptorDelOtroPeerConSuOrigen() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        List<Evento> recibidos = suscribir(pc2, "PRUEBA");
        esperar(() -> pc1.getNumeroPeers() == 1, "no se conectaron");

        pc1.publicar("PRUEBA", "hola;con;separadores");

        esperar(() -> recibidos.size() == 1, "el evento no llego");
        assertEquals(new Evento("PRUEBA", "hola;con;separadores", pc1.getId()), recibidos.get(0));
    }

    @Test
    void soloLlegaALosSuscritosAEseTipoYNoAQuienLoPublica() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        List<Evento> propios = suscribir(pc1, "A");
        List<Evento> otroTipo = suscribir(pc2, "B");
        List<Evento> tipoA = suscribir(pc2, "A");
        esperar(() -> pc1.getNumeroPeers() == 1, "no se conectaron");

        pc1.publicar("A", "1");

        esperar(() -> tipoA.size() == 1, "el evento no llego");
        Thread.sleep(100);
        assertTrue(propios.isEmpty());
        assertTrue(otroTipo.isEmpty());
    }

    @Test
    void llegaAunqueLosPeersNoEstenConectadosDirectoYSoloUnaVez() throws Exception {
        // pc1 - pc2 - pc3, y pc3 tambien con pc1: hay dos caminos, pero se entrega una vez.
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaComunicacion pc3 = red(pc2);
        List<Evento> recibidos = suscribir(pc3, "PRUEBA");
        esperar(() -> pc2.getNumeroPeers() == 2, "no se conectaron");

        pc1.publicar("PRUEBA", "x");
        esperar(() -> recibidos.size() == 1, "el evento no llego a la pc3");
        pc3.conectar("localhost:" + pc1.getPuerto());
        Thread.sleep(200);

        assertEquals(1, recibidos.size());
    }

    @Test
    void quienSeConectaTardeYQuienSeSuscribeTardeRecibenElHistorial() throws Exception {
        FachadaComunicacion pc1 = red();
        pc1.publicar("PRUEBA", "antes");

        FachadaComunicacion pc2 = red(pc1);
        Thread.sleep(200);
        List<Evento> recibidos = suscribir(pc2, "PRUEBA");

        esperar(() -> recibidos.size() == 1, "el historial no llego");
        assertEquals("antes", recibidos.get(0).datos());
    }

    @Test
    void avisaCuandoUnPeerSeVaPeroNoCuandoSeDetieneElMismo() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        List<String> salieron1 = new CopyOnWriteArrayList<>();
        List<String> salieron2 = new CopyOnWriteArrayList<>();
        pc1.agregarOyentePeers(salieron1::add);
        pc2.agregarOyentePeers(salieron2::add);
        esperar(() -> pc1.getNumeroPeers() == 1, "no se conectaron");
        Thread.sleep(100);

        pc2.detener();

        esperar(() -> salieron1.equals(List.of(pc2.getId())), "pc1 no se entero de que pc2 se fue");
        assertTrue(salieron2.isEmpty());

        // Quien se registra despues tambien se entera.
        List<String> tarde = new CopyOnWriteArrayList<>();
        pc1.agregarOyentePeers(tarde::add);
        assertEquals(List.of(pc2.getId()), tarde);
    }

    @Test
    void noAceptaTiposConSeparador() throws Exception {
        FachadaComunicacion pc1 = red();

        assertThrows(IllegalArgumentException.class, () -> pc1.publicar("MAL;TIPO", "x"));
        assertThrows(IllegalArgumentException.class, () -> pc1.publicar(" ", "x"));
    }

    // ---------- Ayudas ----------

    private FachadaComunicacion red(FachadaComunicacion... conectarA) throws IOException {
        List<String> direcciones = new ArrayList<>();
        for (FachadaComunicacion otra : conectarA) {
            direcciones.add("localhost:" + otra.getPuerto());
        }
        FachadaComunicacion red = new FachadaComunicacion(0, direcciones);
        redes.add(red);
        return red;
    }

    private static List<Evento> suscribir(FachadaComunicacion red, String tipo) {
        List<Evento> recibidos = new CopyOnWriteArrayList<>();
        red.suscribir(tipo, recibidos::add);
        return recibidos;
    }

    private static void esperar(BooleanSupplier condicion, String error) throws InterruptedException {
        long limite = System.currentTimeMillis() + ESPERA_MS;
        while (!condicion.getAsBoolean()) {
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError(error);
            }
            Thread.sleep(20);
        }
    }
}
