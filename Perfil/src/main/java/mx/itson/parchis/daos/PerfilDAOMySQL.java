package mx.itson.parchis.daos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;

/**
 * Implementación MySQL de IPerfilDAO.
 * Todo el SQL de la aplicación para Perfil vive en esta clase.
 * La conexion se lee de config.properties con ConexionBD
 */
public class PerfilDAOMySQL implements IPerfilDAO {

    // ---------- SQL ----------
    private static final String SQL_INSERT =
            "INSERT INTO perfil (nombre, color, avatar) VALUES (?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE perfil SET color = ?, avatar = ? WHERE nombre = ?";

    private static final String SQL_DELETE =
            "DELETE FROM perfil WHERE nombre = ?";

    private static final String SQL_SELECT_BY_NOMBRE =
            "SELECT nombre, color, avatar FROM perfil WHERE nombre = ?";

    private static final String SQL_SELECT_ALL =
            "SELECT nombre, color, avatar FROM perfil ORDER BY nombre";

    // ---------- Configuracion ----------
    private final ConexionBD conexion;

    /** Lee la conexion de config.properties (ver ConexionBD). */
    public PerfilDAOMySQL() {
        this.conexion = new ConexionBD();
    }

    private Connection getConnection() throws SQLException {
        return conexion.abrir();
    }

    // ---------- Operaciones ----------
    @Override
    public void insertar(JugadorDTO perfil) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {

            ps.setString(1, perfil.getNombre());
            ps.setString(2, perfil.getColor().name());
            ps.setInt(3, perfil.getAvatar());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean actualizar(JugadorDTO perfil) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {

            ps.setString(1, perfil.getColor().name());
            ps.setInt(2, perfil.getAvatar());
            ps.setString(3, perfil.getNombre());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean eliminar(String nombre) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {

            ps.setString(1, nombre);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public JugadorDTO buscarPorNombre(String nombre) throws SQLException {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_BY_NOMBRE)) {

            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    @Override
    public List<JugadorDTO> listar() throws SQLException {
        List<JugadorDTO> lista = new ArrayList<>();
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    private JugadorDTO mapear(ResultSet rs) throws SQLException {
        return new JugadorDTO(
                rs.getString("nombre"),
                ColorFicha.valueOf(rs.getString("color")),
                rs.getInt("avatar"));
    }
}