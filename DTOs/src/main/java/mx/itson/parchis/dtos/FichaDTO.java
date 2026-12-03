package mx.itson.parchis.dtos;

/**
 * avance: -1 en casa, 0 a 63 en el recorrido (0 es su salida), 64 a 70 en su pasillo y 71 en la meta.
 * casilla: casilla del recorrido (0 a 67), o -1 si no está en el recorrido.
 */
public record FichaDTO(ColorFicha color, int numero, int avance, int casilla) {

    public static final int EN_CASA = -1;
    public static final int PRIMERA_DEL_PASILLO = 64;
    public static final int META = 71;

    public boolean enCasa() {
        return avance == EN_CASA;
    }

    public boolean enPasillo() {
        return avance >= PRIMERA_DEL_PASILLO && avance < META;
    }

    public boolean enMeta() {
        return avance == META;
    }
}
