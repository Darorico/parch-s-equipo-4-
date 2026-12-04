package mx.itson.parchis.partida;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import mx.itson.parchis.daos.IEstadisticasDAO;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.ResultadoPartida;

/** CU-05: la base de datos de una computadora, en memoria, para las pruebas sin MySQL. */
final class EstadisticasDAOEnMemoria implements IEstadisticasDAO {

    private final Map<String, EstadisticasDTO> filas = new HashMap<>();
    boolean fallar;
    int guardadas;

    @Override
    public synchronized void registrarResultado(String nombre, ResultadoPartida resultado) throws SQLException {
        if (fallar) {
            throw new SQLException("Base de datos no disponible");
        }
        guardadas++;
        EstadisticasDTO e = buscarPorNombre(nombre);
        filas.put(nombre, new EstadisticasDTO(nombre, e.jugadas() + 1,
                e.ganadas() + (resultado == ResultadoPartida.GANO ? 1 : 0),
                e.abandonadas() + (resultado == ResultadoPartida.ABANDONO ? 1 : 0)));
    }

    @Override
    public synchronized EstadisticasDTO buscarPorNombre(String nombre) throws SQLException {
        if (fallar) {
            throw new SQLException("Base de datos no disponible");
        }
        return filas.getOrDefault(nombre, EstadisticasDTO.sinPartidas(nombre));
    }
}
