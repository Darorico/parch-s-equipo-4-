package mx.itson.parchis.bos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import mx.itson.parchis.daos.IEstadisticasDAO;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.ResultadoPartida;
import org.junit.jupiter.api.Test;

/**
 * CU-05: reglas de EstadisticasBO. No usan MySQL: el DAO es uno falso en memoria.
 */
class EstadisticasBOTest {

    /** DAO en memoria que puede simular una falla de la base. */
    private static class EstadisticasDAOFalso implements IEstadisticasDAO {

        private final Map<String, EstadisticasDTO> filas = new HashMap<>();
        private boolean fallar;

        @Override
        public void registrarResultado(String nombre, ResultadoPartida resultado) throws SQLException {
            if (fallar) {
                throw new SQLException("Base de datos no disponible");
            }
            EstadisticasDTO e = filas.getOrDefault(nombre, EstadisticasDTO.sinPartidas(nombre));
            filas.put(nombre, new EstadisticasDTO(nombre, e.jugadas() + 1,
                    e.ganadas() + (resultado == ResultadoPartida.GANO ? 1 : 0),
                    e.abandonadas() + (resultado == ResultadoPartida.ABANDONO ? 1 : 0)));
        }

        @Override
        public EstadisticasDTO buscarPorNombre(String nombre) throws SQLException {
            if (fallar) {
                throw new SQLException("Base de datos no disponible");
            }
            return filas.getOrDefault(nombre, EstadisticasDTO.sinPartidas(nombre));
        }
    }

    private final EstadisticasDAOFalso dao = new EstadisticasDAOFalso();
    private final EstadisticasBO bo = new EstadisticasBO(dao);

    @Test
    void unJugadorSinPartidasTieneTodoEnCero() {
        assertEquals(new EstadisticasDTO("Ana", 0, 0, 0), bo.obtener("Ana"));
    }

    @Test
    void registrarRegresaLasEstadisticasYaConLaPartida() {
        EstadisticasDTO e = bo.registrarResultado("Ana", ResultadoPartida.GANO);

        assertEquals(new EstadisticasDTO("Ana", 1, 1, 0), e);
    }

    @Test
    void lasPartidasSeVanSumando() {
        bo.registrarResultado("Ana", ResultadoPartida.GANO);
        bo.registrarResultado("Ana", ResultadoPartida.PERDIO);
        bo.registrarResultado("Ana", ResultadoPartida.ABANDONO);
        EstadisticasDTO e = bo.registrarResultado("Ana", ResultadoPartida.PERDIO);

        assertEquals(4, e.jugadas());
        assertEquals(1, e.ganadas());
        assertEquals(2, e.perdidas());
        assertEquals(1, e.abandonadas());
    }

    @Test
    void cadaJugadorTieneSusPropiasEstadisticas() {
        bo.registrarResultado("Ana", ResultadoPartida.GANO);
        bo.registrarResultado("Beto", ResultadoPartida.PERDIO);

        assertEquals(new EstadisticasDTO("Ana", 1, 1, 0), bo.obtener("Ana"));
        assertEquals(new EstadisticasDTO("Beto", 1, 0, 0), bo.obtener("Beto"));
    }

    @Test
    void elNombreSeGuardaSinEspaciosAlInicioNiAlFinal() {
        bo.registrarResultado("  Ana ", ResultadoPartida.GANO);

        assertEquals(1, bo.obtener("Ana").ganadas());
    }

    @Test
    void faltaElNombreOElResultado() {
        assertThrows(IllegalArgumentException.class, () -> bo.registrarResultado(null, ResultadoPartida.GANO));
        assertThrows(IllegalArgumentException.class, () -> bo.registrarResultado("  ", ResultadoPartida.GANO));
        assertThrows(IllegalArgumentException.class, () -> bo.registrarResultado("Ana", null));
        assertThrows(IllegalArgumentException.class, () -> bo.obtener(""));
    }

    @Test
    void siFallaLaBaseAvisaConIllegalStateException() {
        dao.fallar = true;

        assertThrows(IllegalStateException.class, () -> bo.registrarResultado("Ana", ResultadoPartida.GANO));
        assertThrows(IllegalStateException.class, () -> bo.obtener("Ana"));
    }
}
