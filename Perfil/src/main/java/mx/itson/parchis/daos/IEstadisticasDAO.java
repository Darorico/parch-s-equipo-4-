package mx.itson.parchis.daos;

import java.sql.SQLException;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.ResultadoPartida;

/**
 * CU-05: acceso a las estadisticas de los jugadores. Cada jugador tiene una fila con sus
 * partidas jugadas, ganadas y abandonadas, ligada a su perfil por el nombre.
 */
public interface IEstadisticasDAO {

    /**
     * Suma una partida jugada al jugador, y ademas una ganada o una abandonada segun el resultado.
     * Si el jugador no tenia estadisticas, se le crean.
     *
     * @param nombre nombre del perfil del jugador (debe existir en la tabla perfil)
     * @param resultado como le fue en la partida
     * @throws SQLException si falla la base de datos o no existe el perfil
     */
    void registrarResultado(String nombre, ResultadoPartida resultado) throws SQLException;

    /**
     * @return las estadisticas del jugador; todo en cero si nunca ha terminado una partida
     * @throws SQLException si falla la base de datos
     */
    EstadisticasDTO buscarPorNombre(String nombre) throws SQLException;
}
