package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.partida.PartidaException;
import mx.itson.parchis.p2p.FachadaComunicacion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * CU-04 Abandonar partida en red: varias FachadaPartida conectadas por P2P en esta misma
 * computadora, cada una con su jugador, como si fueran computadoras distintas.
 */
class AbandonarPartidaRedTest {

    private static final long ESPERA_MS = 3000;
    private static final ColorFicha ROJO = ColorFicha.ROJO;
    private static final ColorFicha VERDE = ColorFicha.VERDE;
    private static final ColorFicha AMARILLO = ColorFicha.AMARILLO;
    private static final List<JugadorDTO> TRES = List.of(
            new JugadorDTO("Ana", ROJO, 1),
            new JugadorDTO("Beto", VERDE, 2),
            new JugadorDTO("Carla", AMARILLO, 3));
    private static final List<JugadorDTO> DOS = TRES.subList(0, 2);

    private final List<FachadaComunicacion> redes = new ArrayList<>();

    @AfterEach
    void cerrar() {
        redes.forEach(FachadaComunicacion::detener);
    }

    @Test
    void sinRedElEventoDeAbandonoQuitaLasFichasYSaltaElTurno() {
        FachadaPartida ana = new FachadaPartida(TRES, ROJO, dado(3));

        ana.recibir(new EventoPartida(0, EventoPartida.ABANDONO, VERDE, 0));

        EstadoPartidaDTO estado = ana.obtenerEstado();
        assertTrue(estado.abandono(VERDE));
        assertEquals(8, estado.fichas().size());
        assertTrue(estado.fichas().stream().noneMatch(f -> f.color() == VERDE));
        assertTrue(estado.mensaje().contains("Beto abandono"));
    }

    @Test
    void quienNoEstaEnTurnoAbandonaYLosDemasDejanDeVerSusFichas() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaComunicacion pc3 = red(pc1);
        FachadaPartida ana = partida(TRES, ROJO, pc1, dado(3));
        FachadaPartida beto = partida(TRES, VERDE, pc2, dado(3));
        FachadaPartida carla = partida(TRES, AMARILLO, pc3, dado());

        carla.abandonarPartida();

        for (FachadaPartida p : List.of(ana, beto, carla)) {
            esperar(() -> p.obtenerEstado().abandonaron().equals(List.of(AMARILLO))
                    && p.obtenerEstado().fichas().size() == 8, "no todos quitaron las fichas de Carla");
        }
        assertTrue(carla.obtenerEstado().abandoneYo());
        assertThrows(PartidaException.class, carla::lanzarDado);

        // El turno se salta a Carla: Ana -> Beto -> Ana.
        ana.lanzarDado();
        esperar(() -> beto.obtenerEstado().esMiTurno(), "el turno no paso a Beto");
        beto.lanzarDado();
        esperar(() -> ana.obtenerEstado().esMiTurno(), "el turno de Carla no se salto");
        assertEquals(ana.obtenerEstado().fichas(), beto.obtenerEstado().fichas());
    }

    @Test
    void siAbandonaQuienEstaEnTurnoElTurnoPasaAlSiguiente() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaComunicacion pc3 = red(pc1);
        FachadaPartida ana = partida(TRES, ROJO, pc1, dado(5));
        FachadaPartida beto = partida(TRES, VERDE, pc2, dado());
        FachadaPartida carla = partida(TRES, AMARILLO, pc3, dado());
        ana.lanzarDado(); // saca un 5: estaba por mover cuando se va

        ana.abandonarPartida();

        esperar(() -> beto.obtenerEstado().esMiTurno() && beto.obtenerEstado().puedoTirar(),
                "el turno no paso a Beto");
        esperar(() -> carla.obtenerEstado().turno() == VERDE && carla.obtenerEstado().abandono(ROJO),
                "Carla no vio el abandono de Ana");
        assertTrue(beto.obtenerEstado().fichas().stream().noneMatch(f -> f.color() == ROJO));
    }

    @Test
    void siSoloQuedaUnJugadorGanaLaPartida() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaPartida ana = partida(DOS, ROJO, pc1, dado());
        FachadaPartida beto = partida(DOS, VERDE, pc2, dado());

        beto.abandonarPartida();

        esperar(() -> ana.obtenerEstado().ganador() == ROJO, "Ana no gano por abandono");
        esperar(() -> beto.obtenerEstado().ganador() == ROJO, "Beto no vio que Ana gano");
        assertFalse(ana.obtenerEstado().puedoTirar());
    }

    @Test
    void siUnaComputadoraSeDesconectaSuJugadorSaleDeLaPartida() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaComunicacion pc3 = red(pc1);
        FachadaPartida ana = partida(TRES, ROJO, pc1, dado(3));
        FachadaPartida beto = partida(TRES, VERDE, pc2, dado(3));
        FachadaPartida carla = partida(TRES, AMARILLO, pc3, dado());
        ana.lanzarDado();
        esperar(() -> carla.obtenerEstado().turno() == VERDE, "Carla no recibio la tirada de Ana");
        Thread.sleep(100);

        // Carla cierra la aplicacion sin presionar "Abandonar". Solo Ana estaba conectada con ella:
        // Ana lo nota y avisa a Beto.
        pc3.detener();

        for (FachadaPartida p : List.of(ana, beto)) {
            esperar(() -> p.obtenerEstado().abandono(AMARILLO)
                    && p.obtenerEstado().fichas().size() == 8, "la desconexion de Carla no se aplico");
        }
        beto.lanzarDado();
        esperar(() -> ana.obtenerEstado().esMiTurno(), "el turno de Carla no se salto");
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

    private static FachadaPartida partida(List<JugadorDTO> orden, ColorFicha color, FachadaComunicacion red,
            IntSupplier dado) {
        FachadaPartida partida = new FachadaPartida(orden, color, dado);
        partida.conectarRed(red);
        return partida;
    }

    private static IntSupplier dado(Integer... valores) {
        Deque<Integer> cola = new ArrayDeque<>(List.of(valores));
        return cola::pop;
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
