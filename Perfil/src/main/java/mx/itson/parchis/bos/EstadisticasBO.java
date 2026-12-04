package mx.itson.parchis.bos;

import java.sql.SQLException;
import mx.itson.parchis.daos.EstadisticasDAOMySQL;
import mx.itson.parchis.daos.IEstadisticasDAO;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.ResultadoPartida;

/**
 * CU-05: logica de negocio de las estadisticas. Usa el DAO solo por su interfaz.
 */
public class EstadisticasBO {

    private final IEstadisticasDAO estadisticasDAO;

    /** Usa EstadisticasDAOMySQL (lee config.properties). */
    public EstadisticasBO() {
        this(new EstadisticasDAOMySQL());
    }

    public EstadisticasBO(IEstadisticasDAO estadisticasDAO) {
        this.estadisticasDAO = estadisticasDAO;
    }

    /**
     * Guarda el resultado de una partida que termino.
     *
     * @return las estadisticas del jugador ya con esta partida
     * @throws IllegalArgumentException si falta el nombre o el resultado
     * @throws IllegalStateException si falla la base de datos
     */
    public EstadisticasDTO registrarResultado(String nombre, ResultadoPartida resultado) {
        validarNombre(nombre);
        if (resultado == null) {
            throw new IllegalArgumentException("El resultado de la partida es obligatorio");
        }
        try {
            estadisticasDAO.registrarResultado(nombre.trim(), resultado);
            return estadisticasDAO.buscarPorNombre(nombre.trim());
        } catch (SQLException e) {
            throw new IllegalStateException("Error al guardar las estadisticas de " + nombre, e);
        }
    }

    /**
     * @return las estadisticas del jugador; todo en cero si nunca ha terminado una partida
     */
    public EstadisticasDTO obtener(String nombre) {
        validarNombre(nombre);
        try {
            return estadisticasDAO.buscarPorNombre(nombre.trim());
        } catch (SQLException e) {
            throw new IllegalStateException("Error al consultar las estadisticas de " + nombre, e);
        }
    }

    private static void validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
    }
}
