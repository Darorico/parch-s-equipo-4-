package mx.itson.parchis.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import mx.itson.parchis.bos.PerfilBO;
import mx.itson.parchis.daos.IPerfilDAO;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.p2p.FachadaComunicacion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del CU-02 Iniciar partida en red: varias FachadaSala conectadas por P2P en esta
 * misma computadora (cada una en un puerto libre), cada una con su propio jugador, como si
 * fueran computadoras distintas. El perfil se guarda en memoria para no necesitar MySQL.
 */
class IniciarPartidaP2PTest {

    /** Tiempo maximo para que un mensaje llegue a los demas peers. */
    private static final long ESPERA_MS = 3000;

    private final List<FachadaSala> peers = new ArrayList<>();

    @AfterEach
    void cerrar() {
        peers.forEach(FachadaSala::desconectarRed);
    }

    @Test
    void laConfirmacionListoLlegaAlOtroPeer() throws Exception {
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2 && pc2.obtenerJugadores().size() == 2,
                "los registros no llegaron a las dos PCs");

        pc1.confirmarListo("Ana");

        esperar(() -> pc2.obtenerJugadoresListos().size() == 1, "la confirmacion de Ana no llego a la PC 2");
        assertEquals("Ana", pc2.obtenerJugadoresListos().get(0).getNombre());
        assertNull(pc2.obtenerInicioPartida(), "con un solo jugador listo no debe iniciar");
    }

    @Test
    void conDosJugadoresListosLaPartidaIniciaIgualEnLasDosPcs() throws Exception {
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2 && pc2.obtenerJugadores().size() == 2,
                "los registros no llegaron a las dos PCs");

        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");

        esperar(() -> pc1.obtenerInicioPartida() != null && pc2.obtenerInicioPartida() != null,
                "la partida no inicio en las dos PCs");
        assertEquals(pc1.obtenerInicioPartida(), pc2.obtenerInicioPartida());
        assertEquals(2, pc1.obtenerInicioPartida().getOrdenTurnos().size());
    }

    @Test
    void conTresPcsTodasLleganAlMismoOrdenAunqueNoEstenConectadasDirecto() throws Exception {
        // PC 2 y PC 3 solo se conectan a PC 1.
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        FachadaSala pc3 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        pc3.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3));
        esperar(() -> pc1.obtenerJugadores().size() == 3 && pc2.obtenerJugadores().size() == 3
                && pc3.obtenerJugadores().size() == 3, "los registros no llegaron a las tres PCs");

        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");
        esperar(() -> pc3.obtenerJugadoresListos().size() == 2, "las confirmaciones no llegaron a la PC 3");
        assertNull(pc3.obtenerInicioPartida(), "falta Carla: no debe iniciar");
        pc3.confirmarListo("Carla");

        esperar(() -> pc1.obtenerInicioPartida() != null && pc2.obtenerInicioPartida() != null
                && pc3.obtenerInicioPartida() != null, "la partida no inicio en las tres PCs");
        assertEquals(pc1.obtenerInicioPartida(), pc2.obtenerInicioPartida());
        assertEquals(pc1.obtenerInicioPartida(), pc3.obtenerInicioPartida());
        // Sentido horario: rojo, verde, azul (empiece quien empiece)
        List<ColorFicha> colores = pc1.obtenerInicioPartida().getOrdenTurnos().stream()
                .map(JugadorDTO::getColor).toList();
        List<List<ColorFicha>> validos = List.of(
                List.of(ColorFicha.ROJO, ColorFicha.VERDE, ColorFicha.AZUL),
                List.of(ColorFicha.VERDE, ColorFicha.AZUL, ColorFicha.ROJO),
                List.of(ColorFicha.AZUL, ColorFicha.ROJO, ColorFicha.VERDE));
        assertTrue(validos.contains(colores), "el orden no es horario: " + colores);
    }

    @Test
    void despuesDeIniciarNadieMasSePuedeRegistrar() throws Exception {
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        esperar(() -> pc2.obtenerJugadores().size() == 1, "el registro de Ana no llego a la PC 2");
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2, "el registro de Beto no llego a la PC 1");
        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");
        esperar(() -> pc1.obtenerInicioPartida() != null && pc2.obtenerInicioPartida() != null,
                "la partida no inicio");

        SalaException e = assertThrows(SalaException.class,
                () -> pc2.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3)));

        assertEquals(SalaException.Motivo.PARTIDA_INICIADA, e.getMotivo());
    }

    @Test
    void unaPcQueSeConectaTardeVeLaPartidaYaIniciada() throws Exception {
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        esperar(() -> pc2.obtenerJugadores().size() == 1, "el registro de Ana no llego a la PC 2");
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2, "el registro de Beto no llego a la PC 1");
        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");
        esperar(() -> pc1.obtenerInicioPartida() != null && pc2.obtenerInicioPartida() != null,
                "la partida no inicio");

        FachadaSala pc3 = peer(pc1);

        esperar(() -> pc3.obtenerInicioPartida() != null, "la PC 3 no se entero del inicio");
        assertEquals(pc1.obtenerInicioPartida(), pc3.obtenerInicioPartida());
        assertThrows(SalaException.class,
                () -> pc3.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3)));
    }

    @Test
    void unRegistroQueLlegaTardeNoEntraYEsaPcSeQuedaConLaMismaPartida() throws Exception {
        FachadaSala pc1 = peer();
        FachadaSala pc2 = peer(pc1);
        pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        esperar(() -> pc2.obtenerJugadores().size() == 1, "el registro de Ana no llego a la PC 2");
        pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2, "el registro de Beto no llego a la PC 1");
        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");
        esperar(() -> pc1.obtenerInicioPartida() != null, "la partida no inicio");

        // La PC 3 registro a Carla sin red y se conecta cuando la partida ya habia iniciado.
        FachadaSala pc3 = new FachadaSala(new PerfilBO(new PerfilDAOEnMemoria()));
        pc3.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3));
        pc3.conectarRed(new FachadaComunicacion(0, List.of("127.0.0.1:" + puerto(pc1))));
        peers.add(pc3);

        esperar(() -> pc1.obtenerInicioPartida().equals(pc3.obtenerInicioPartida()),
                "la PC 3 no se quedo con la misma partida");
        assertFalse(pc3.obtenerJugadores().stream().anyMatch(j -> j.getNombre().equals("Carla")));
        assertEquals(2, pc1.obtenerJugadores().size(), "Carla no debe entrar a la partida ya iniciada");
        assertNotNull(pc2.obtenerInicioPartida());
    }

    // ---------- Ayudas ----------

    /** Crea un peer en un puerto libre y lo conecta a los peers indicados. */
    private FachadaSala peer(FachadaSala... conectarA) throws IOException {
        FachadaSala fachada = new FachadaSala(new PerfilBO(new PerfilDAOEnMemoria()));
        List<String> direcciones = new ArrayList<>();
        for (FachadaSala otro : conectarA) {
            direcciones.add("127.0.0.1:" + puerto(otro));
        }
        fachada.conectarRed(new FachadaComunicacion(0, direcciones));
        peers.add(fachada);
        return fachada;
    }

    /** Puerto donde escucha la red de esa sala. */
    private static int puerto(FachadaSala sala) {
        return ((FachadaComunicacion) sala.getComunicacion()).getPuerto();
    }

    private static void esperar(BooleanSupplier condicion, String mensaje) throws InterruptedException {
        long limite = System.currentTimeMillis() + ESPERA_MS;
        while (System.currentTimeMillis() < limite) {
            if (condicion.getAsBoolean()) {
                return;
            }
            Thread.sleep(20);
        }
        assertTrue(condicion.getAsBoolean(), mensaje);
    }

    /** IPerfilDAO falso: guarda los perfiles en un mapa, sin MySQL. */
    private static final class PerfilDAOEnMemoria implements IPerfilDAO {

        private final Map<String, JugadorDTO> perfiles = new HashMap<>();

        @Override
        public void insertar(JugadorDTO perfil) {
            perfiles.put(perfil.getNombre(), perfil);
        }

        @Override
        public boolean actualizar(JugadorDTO perfil) {
            return perfiles.replace(perfil.getNombre(), perfil) != null;
        }

        @Override
        public boolean eliminar(String nombre) {
            return perfiles.remove(nombre) != null;
        }

        @Override
        public JugadorDTO buscarPorNombre(String nombre) {
            return perfiles.get(nombre);
        }

        @Override
        public List<JugadorDTO> listar() {
            return new ArrayList<>(perfiles.values());
        }
    }
}
