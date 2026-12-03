package mx.itson.parchis.fabricarsala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import mx.itson.parchis.bos.PerfilBO;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del CU-02 Iniciar partida contra IFachadaSala: una por flujo.
 * La fachada se pide a la fabrica, asi que sirven igual con el mock que con FachadaSala.
 *
 * Con la fachada real necesitan MySQL y Config/config.properties (el registro guarda el
 * perfil); si no estan, se saltan en lugar de fallar. Al terminar se borran los perfiles.
 */
class IniciarPartidaFachadaTest {

    private static final String SUFIJO = Long.toString(System.currentTimeMillis() % 1_000_000);

    private static final boolean MODO_REAL = !FabricaSala.MODO_MOCK.equalsIgnoreCase(
            System.getProperty(FabricaSala.PROPIEDAD_MODO, FabricaSala.MODO_REAL));

    private static PerfilBO perfiles;
    private static String motivoSinBase;

    private final List<String> nombresUsados = new ArrayList<>();
    private IFachadaSala fachada;

    @BeforeAll
    static void revisarBase() {
        if (!MODO_REAL) {
            return;
        }
        try {
            perfiles = new PerfilBO();
            perfiles.listar();
        } catch (IllegalStateException e) {
            perfiles = null;
            motivoSinBase = "Sin conexion a MySQL: " + e.getMessage();
        }
    }

    @BeforeEach
    void setUp() {
        assumeTrue(!MODO_REAL || perfiles != null, motivoSinBase);
        fachada = FabricaSala.crearFachada();
    }

    @AfterEach
    void limpiar() {
        if (perfiles != null) {
            for (String n : nombresUsados) {
                perfiles.eliminar(n);
            }
        }
    }

    private String registrar(String base, ColorFicha color) throws SalaException {
        String n = base + "P" + SUFIJO;
        nombresUsados.add(n);
        fachada.registrarJugador(new JugadorDTO(n, color, 1));
        return n;
    }

    @Test
    void iniciaCuandoTodosEstanListosFlujoNormal() throws SalaException {
        String ana = registrar("Ana", ColorFicha.ROJO);
        String beto = registrar("Beto", ColorFicha.AZUL);
        String carla = registrar("Carla", ColorFicha.VERDE);

        fachada.confirmarListo(ana);
        fachada.confirmarListo(beto);
        assertNull(fachada.obtenerInicioPartida());
        fachada.confirmarListo(carla);

        InicioPartidaDTO inicio = fachada.obtenerInicioPartida();
        assertNotNull(inicio);
        assertEquals(3, inicio.getOrdenTurnos().size());
        assertTrue(inicio.getOrdenTurnos().containsAll(fachada.obtenerJugadores()));
    }

    @Test
    void conUnSoloJugadorNoIniciaA3() throws SalaException {
        String ana = registrar("Ana", ColorFicha.ROJO);

        fachada.confirmarListo(ana);

        assertNull(fachada.obtenerInicioPartida());
        assertEquals(1, fachada.obtenerJugadoresListos().size());
    }

    @Test
    void fallaSiQuienConfirmaNoEstaRegistradoA1() {
        SalaException e = assertThrows(SalaException.class, () -> fachada.confirmarListo("NadieP" + SUFIJO));

        assertEquals(SalaException.Motivo.NO_REGISTRADO, e.getMotivo());
    }

    @Test
    void fallaSiLaPartidaYaInicioA2() throws SalaException {
        String ana = registrar("Ana", ColorFicha.ROJO);
        String beto = registrar("Beto", ColorFicha.AZUL);
        fachada.confirmarListo(ana);
        fachada.confirmarListo(beto);

        SalaException e = assertThrows(SalaException.class,
                () -> fachada.registrarJugador(new JugadorDTO("Zoe", ColorFicha.VERDE, 1)));

        assertEquals(SalaException.Motivo.PARTIDA_INICIADA, e.getMotivo());
        assertEquals(2, fachada.obtenerJugadores().size());
    }
}
