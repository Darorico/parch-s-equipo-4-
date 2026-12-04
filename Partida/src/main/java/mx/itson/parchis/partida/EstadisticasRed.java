package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;

/**
 * CU-05: estadisticas de un jugador tal como viajan por la red, de su computadora a las demas.
 * Viaja el color y no el nombre: el color identifica al jugador dentro de la partida y no
 * puede traer el separador ";".
 */
record EstadisticasRed(ColorFicha color, int jugadas, int ganadas, int abandonadas) {

    private static final String SEPARADOR = ";";

    static EstadisticasRed de(ColorFicha color, EstadisticasDTO e) {
        return new EstadisticasRed(color, e.jugadas(), e.ganadas(), e.abandonadas());
    }

    EstadisticasDTO aDTO(String nombre) {
        return new EstadisticasDTO(nombre, jugadas, ganadas, abandonadas);
    }

    String aTexto() {
        return String.join(SEPARADOR, color.name(), String.valueOf(jugadas), String.valueOf(ganadas),
                String.valueOf(abandonadas));
    }

    /** @return las estadisticas, o null si el texto no tiene el formato */
    static EstadisticasRed deTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String[] partes = texto.split(SEPARADOR);
        if (partes.length != 4) {
            return null;
        }
        try {
            EstadisticasRed e = new EstadisticasRed(ColorFicha.valueOf(partes[0]), Integer.parseInt(partes[1]),
                    Integer.parseInt(partes[2]), Integer.parseInt(partes[3]));
            return e.jugadas() >= 0 && e.ganadas() >= 0 && e.abandonadas() >= 0 ? e : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
