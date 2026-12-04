package mx.itson.parchis.daos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.dtos.ResultadoPartida;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * CU-05: pruebas de EstadisticasDAOMySQL contra la base parchis real.
 * Necesitan MySQL y Config/config.properties; si no estan, se saltan en lugar de fallar.
 * Cada prueba borra los perfiles que inserto, y con ellos sus estadisticas.
 */
class EstadisticasDAOMySQLTest {

    private static PerfilDAOMySQL perfiles;
    private static EstadisticasDAOMySQL dao;
    private static String motivoSinBase;

    private final List<String> insertados = new ArrayList<>();
    private String nombre;

    @BeforeAll
    static void conectar() {
        try {
            perfiles = new PerfilDAOMySQL();
            dao = new EstadisticasDAOMySQL();
            dao.buscarPorNombre("nadie");
        } catch (IllegalStateException | SQLException e) {
            dao = null;
            motivoSinBase = "Sin conexion a MySQL: " + e.getMessage();
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        assumeTrue(dao != null, motivoSinBase);
        nombre = "prueba_" + System.nanoTime();
        perfiles.insertar(new JugadorDTO(nombre, ColorFicha.ROJO, 1));
        insertados.add(nombre);
    }

    @AfterEach
    void limpiar() throws SQLException {
        for (String n : insertados) {
            perfiles.eliminar(n);
        }
    }

    @Test
    void sinPartidasRegresaTodoEnCero() throws SQLException {
        assertEquals(EstadisticasDTO.sinPartidas(nombre), dao.buscarPorNombre(nombre));
    }

    @Test
    void laPrimeraPartidaCreaSuFila() throws SQLException {
        dao.registrarResultado(nombre, ResultadoPartida.GANO);

        assertEquals(new EstadisticasDTO(nombre, 1, 1, 0), dao.buscarPorNombre(nombre));
    }

    @Test
    void lasSiguientesPartidasSeSuman() throws SQLException {
        dao.registrarResultado(nombre, ResultadoPartida.GANO);
        dao.registrarResultado(nombre, ResultadoPartida.PERDIO);
        dao.registrarResultado(nombre, ResultadoPartida.ABANDONO);

        assertEquals(new EstadisticasDTO(nombre, 3, 1, 1), dao.buscarPorNombre(nombre));
    }

    @Test
    void noSeGuardanEstadisticasDeUnJugadorSinPerfil() {
        assertThrows(SQLException.class,
                () -> dao.registrarResultado("sin_perfil_" + System.nanoTime(), ResultadoPartida.GANO));
    }

    @Test
    void alBorrarElPerfilSeBorranSusEstadisticas() throws SQLException {
        dao.registrarResultado(nombre, ResultadoPartida.GANO);

        perfiles.eliminar(nombre);

        assertEquals(EstadisticasDTO.sinPartidas(nombre), dao.buscarPorNombre(nombre));
    }
}
