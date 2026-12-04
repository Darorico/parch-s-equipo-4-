package mx.itson.parchis.daos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.ResultadoPartida;

/**
 * Implementacion MySQL de IEstadisticasDAO (CU-05). Todo el SQL de las estadisticas vive aqui.
 *
 * La tabla estadisticas se crea sola la primera vez que se usa (CREATE TABLE IF NOT EXISTS),
 * para que las computadoras que ya tenian la base del CU-01 no tengan que volver a correr el script.
 * Esta ligada a perfil: si se borra un perfil, se borran sus estadisticas.
 */
public class EstadisticasDAOMySQL implements IEstadisticasDAO {

    // ---------- SQL ----------
    private static final String SQL_CREAR_TABLA =
            "CREATE TABLE IF NOT EXISTS estadisticas ("
            + " nombre varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,"
            + " partidas_jugadas int NOT NULL DEFAULT 0,"
            + " partidas_ganadas int NOT NULL DEFAULT 0,"
            + " partidas_abandonadas int NOT NULL DEFAULT 0,"
            + " PRIMARY KEY (nombre),"
            + " CONSTRAINT fk_estadisticas_perfil FOREIGN KEY (nombre) REFERENCES perfil (nombre)"
            + " ON DELETE CASCADE ON UPDATE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

    /** Si ya tiene fila, suma; si no, la crea con esta partida. */
    private static final String SQL_REGISTRAR =
            "INSERT INTO estadisticas (nombre, partidas_jugadas, partidas_ganadas, partidas_abandonadas)"
            + " VALUES (?, 1, ?, ?)"
            + " ON DUPLICATE KEY UPDATE partidas_jugadas = partidas_jugadas + 1,"
            + " partidas_ganadas = partidas_ganadas + ?,"
            + " partidas_abandonadas = partidas_abandonadas + ?";

    private static final String SQL_SELECT_BY_NOMBRE =
            "SELECT nombre, partidas_jugadas, partidas_ganadas, partidas_abandonadas"
            + " FROM estadisticas WHERE nombre = ?";

    // ---------- Configuracion ----------
    private final ConexionBD conexion;
    private volatile boolean tablaLista;

    /** Lee la conexion de config.properties (ver ConexionBD). */
    public EstadisticasDAOMySQL() {
        this.conexion = new ConexionBD();
    }

    private Connection getConnection() throws SQLException {
        Connection con = conexion.abrir();
        if (!tablaLista) {
            try (Statement st = con.createStatement()) {
                st.execute(SQL_CREAR_TABLA);
                tablaLista = true;
            } catch (SQLException e) {
                con.close();
                throw e;
            }
        }
        return con;
    }

    // ---------- Operaciones ----------
    @Override
    public void registrarResultado(String nombre, ResultadoPartida resultado) throws SQLException {
        int gano = resultado == ResultadoPartida.GANO ? 1 : 0;
        int abandono = resultado == ResultadoPartida.ABANDONO ? 1 : 0;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_REGISTRAR)) {

            ps.setString(1, nombre);
            ps.setInt(2, gano);
            ps.setInt(3, abandono);
            ps.setInt(4, gano);
            ps.setInt(5, abandono);
            ps.executeUpdate();
        }
    }

    @Override
    public EstadisticasDTO buscarPorNombre(String nombre) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_BY_NOMBRE)) {

            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return EstadisticasDTO.sinPartidas(nombre);
                }
                return new EstadisticasDTO(
                        rs.getString("nombre"),
                        rs.getInt("partidas_jugadas"),
                        rs.getInt("partidas_ganadas"),
                        rs.getInt("partidas_abandonadas"));
            }
        }
    }
}
