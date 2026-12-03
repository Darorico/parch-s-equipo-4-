package mx.itson.parchis.sala;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Confirmacion "Listo" de un jugador tal como viaja entre peers (CU-02 en red).
 *
 * Lleva el numero al azar que genero el jugador al confirmar; con los numeros de todos
 * se elige quien empieza (ver ReglaInicioPartida).
 * En la red es una sola linea: {@code LISTO;nombre;azar} (el nombre va codificado).
 *
 * Es un record: dos confirmaciones con los mismos datos son la misma confirmacion,
 * asi cada peer reconoce las que ya conoce y no las procesa dos veces.
 */
record ListoRed(String nombre, int azar) {

    private static final String TIPO = "LISTO";
    private static final String SEPARADOR = ";";

    /** Convierte la confirmacion a la linea que se manda por la red. */
    String aTexto() {
        return String.join(SEPARADOR, TIPO,
                URLEncoder.encode(nombre, StandardCharsets.UTF_8),
                Integer.toString(azar));
    }

    /**
     * Reconstruye una confirmacion a partir de la linea recibida.
     *
     * @return la confirmacion, o null si la linea no es una confirmacion valida
     */
    static ListoRed deTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String[] partes = texto.split(SEPARADOR, -1);
        if (partes.length != 3 || !TIPO.equals(partes[0])) {
            return null;
        }
        try {
            String nombre = URLDecoder.decode(partes[1], StandardCharsets.UTF_8);
            if (nombre.isBlank()) {
                return null;
            }
            return new ListoRed(nombre, Integer.parseInt(partes[2]));
        } catch (IllegalArgumentException e) {
            // numero o codificacion invalidos
            return null;
        }
    }
}
