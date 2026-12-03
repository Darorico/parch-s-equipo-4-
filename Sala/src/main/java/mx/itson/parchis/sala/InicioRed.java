package mx.itson.parchis.sala;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Aviso de que la partida inicio, tal como viaja entre peers (CU-02 en red).
 *
 * Cada peer calcula por su cuenta el inicio con la misma regla, pero ademas el primero que
 * lo calcula lo avisa. Asi, si a un peer le llego un registro de ultimo momento que los demas
 * no alcanzaron a ver, de todos modos se queda con la misma partida que el resto.
 * En la red es una sola linea: {@code INICIO;nombre1,nombre2,...} en el orden de los turnos
 * (cada nombre va codificado, asi una coma en el nombre no rompe el mensaje).
 */
record InicioRed(List<String> ordenNombres) {

    private static final String TIPO = "INICIO";
    private static final String SEPARADOR = ";";
    private static final String SEPARADOR_NOMBRES = ",";

    InicioRed {
        ordenNombres = List.copyOf(ordenNombres);
    }

    /** Aviso que corresponde a un orden de turnos ya calculado. */
    static InicioRed de(List<Jugador> orden) {
        return new InicioRed(orden.stream().map(Jugador::getNombre).toList());
    }

    /** Convierte el aviso a la linea que se manda por la red. */
    String aTexto() {
        List<String> codificados = new ArrayList<>();
        for (String nombre : ordenNombres) {
            codificados.add(URLEncoder.encode(nombre, StandardCharsets.UTF_8));
        }
        return TIPO + SEPARADOR + String.join(SEPARADOR_NOMBRES, codificados);
    }

    /**
     * Reconstruye el aviso a partir de la linea recibida.
     *
     * @return el aviso, o null si la linea no es un aviso de inicio valido
     */
    static InicioRed deTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String[] partes = texto.split(SEPARADOR, -1);
        if (partes.length != 2 || !TIPO.equals(partes[0]) || partes[1].isBlank()) {
            return null;
        }
        try {
            List<String> nombres = new ArrayList<>();
            for (String codificado : partes[1].split(SEPARADOR_NOMBRES, -1)) {
                String nombre = URLDecoder.decode(codificado, StandardCharsets.UTF_8);
                if (nombre.isBlank()) {
                    return null;
                }
                nombres.add(nombre);
            }
            return new InicioRed(nombres);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
