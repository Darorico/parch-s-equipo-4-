package mx.itson.parchis.daos;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Datos de conexion a MySQL que comparten los DAO de Perfil (perfil y estadisticas).
 * Se leen de config.properties (classpath o carpeta de trabajo); ese archivo no se sube a GitHub.
 */
public final class ConexionBD {

    static final String CONFIG_FILE = "config.properties";

    private final String url;
    private final String user;
    private final String password;

    /**
     * @throws IllegalStateException si no se encuentra config.properties o le faltan datos
     */
    public ConexionBD() {
        Properties props = cargarConfig();
        this.url = props.getProperty("db.url");
        this.user = props.getProperty("db.user");
        this.password = props.getProperty("db.password");

        if (url == null || user == null || password == null) {
            throw new IllegalStateException(
                    "Faltan db.url, db.user o db.password en " + CONFIG_FILE);
        }
    }

    private static Properties cargarConfig() {
        Properties props = new Properties();
        // 1) Classpath (por ejemplo src/main/resources)
        try (InputStream in = ConexionBD.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                props.load(in);
                return props;
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + CONFIG_FILE + " del classpath", e);
        }
        // 2) Carpeta de trabajo
        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("No se encontro " + CONFIG_FILE, e);
        }
    }

    /** Abre una conexion nueva; quien la pide la cierra. */
    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
