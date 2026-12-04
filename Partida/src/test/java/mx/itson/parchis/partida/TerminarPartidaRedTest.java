package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import mx.itson.parchis.bos.EstadisticasBO;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.p2p.FachadaComunicacion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * CU-05 en red: varias FachadaPartida conectadas por P2P en esta misma computadora, cada una
 * con su jugador y su propia base de datos (en memoria), como si fueran computadoras distintas.
 */
class TerminarPartidaRedTest {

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
    void cadaComputadoraGuardaLaDeSuJugadorYVeLasDeLosDemas() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        EstadisticasDAOEnMemoria baseAna = new EstadisticasDAOEnMemoria();
        EstadisticasDAOEnMemoria baseBeto = new EstadisticasDAOEnMemoria();
        FachadaPartida ana = partida(DOS, ROJO, pc1, baseAna);
        FachadaPartida beto = partida(DOS, VERDE, pc2, baseBeto);

        beto.abandonarPartida();

        esperar(() -> ana.obtenerEstado().ganador() == ROJO, "Ana no gano");
        EstadisticasDTO deAna = new EstadisticasDTO("Ana", 1, 1, 0);
        EstadisticasDTO deBeto = new EstadisticasDTO("Beto", 1, 0, 1);
        esperar(() -> deBeto.equals(ana.obtenerEstadisticas(VERDE)), "a Ana no le llegaron las de Beto");
        esperar(() -> deAna.equals(beto.obtenerEstadisticas(ROJO)), "a Beto no le llegaron las de Ana");
        assertEquals(deAna, ana.obtenerEstadisticas(ROJO));
        assertEquals(deBeto, beto.obtenerEstadisticas(VERDE));
        // Cada base solo tiene a su propio jugador
        assertEquals(1, baseAna.guardadas);
        assertEquals(1, baseBeto.guardadas);
        assertEquals(EstadisticasDTO.sinPartidas("Beto"), baseAna.buscarPorNombre("Beto"));
        assertEquals(EstadisticasDTO.sinPartidas("Ana"), baseBeto.buscarPorNombre("Ana"));
    }

    @Test
    void conTresJugadoresTodosVenLasEstadisticasDeTodos() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaComunicacion pc3 = red(pc1);
        FachadaPartida ana = partida(TRES, ROJO, pc1, new EstadisticasDAOEnMemoria());
        FachadaPartida beto = partida(TRES, VERDE, pc2, new EstadisticasDAOEnMemoria());
        FachadaPartida carla = partida(TRES, AMARILLO, pc3, new EstadisticasDAOEnMemoria());

        carla.abandonarPartida();
        esperar(() -> beto.obtenerEstado().abandono(AMARILLO), "Carla no salio");
        beto.abandonarPartida();

        for (FachadaPartida p : List.of(ana, beto, carla)) {
            esperar(() -> p.obtenerEstado().ganador() == ROJO, "Ana no gano en todas las computadoras");
            esperar(() -> TRES.stream().map(JugadorDTO::getColor)
                    .map(p::obtenerEstadisticas).allMatch(Objects::nonNull),
                    "no llegaron las estadisticas de todos");
            assertEquals(new EstadisticasDTO("Ana", 1, 1, 0), p.obtenerEstadisticas(ROJO));
            assertEquals(new EstadisticasDTO("Beto", 1, 0, 1), p.obtenerEstadisticas(VERDE));
            assertEquals(new EstadisticasDTO("Carla", 1, 0, 1), p.obtenerEstadisticas(AMARILLO));
        }
    }

    @Test
    void quienAbreLaPartidaTardeTambienRecibeLasEstadisticas() throws Exception {
        FachadaComunicacion pc1 = red();
        FachadaComunicacion pc2 = red(pc1);
        FachadaPartida ana = partida(DOS, ROJO, pc1, new EstadisticasDAOEnMemoria());
        FachadaPartida beto = partida(DOS, VERDE, pc2, new EstadisticasDAOEnMemoria());
        beto.abandonarPartida();
        esperar(() -> ana.obtenerEstadisticas(ROJO) != null, "Ana no guardo sus estadisticas");

        // Otra ventana de la partida en la computadora de Beto, que se suscribe despues
        FachadaPartida betoTarde = partida(DOS, VERDE, pc2, new EstadisticasDAOEnMemoria());

        esperar(() -> new EstadisticasDTO("Ana", 1, 1, 0).equals(betoTarde.obtenerEstadisticas(ROJO)),
                "no llegaron las estadisticas que ya se habian mandado");
    }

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
            EstadisticasDAOEnMemoria base) {
        FachadaPartida partida = new FachadaPartida(orden, color, () -> 3);
        partida.conectarEstadisticas(new EstadisticasBO(base));
        partida.conectarRed(red);
        return partida;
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
