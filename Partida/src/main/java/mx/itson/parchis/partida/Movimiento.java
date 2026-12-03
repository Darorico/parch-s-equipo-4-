package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

/**
 * Lo que pasó en un movimiento (CU-06), con sus extensiones: si la ficha salió de su casa
 * (CU-05) y si capturó a una rival (CU-07). Es lo que se manda a los demás peers y lo que
 * la pantalla usa para mostrar el cambio.
 *
 * @param color color de la ficha que se movió
 * @param ficha número de la ficha que se movió (1 a 4)
 * @param desde avance antes de moverse ({@link Tablero#EN_CASA} si salió de su casa)
 * @param hasta avance después de moverse
 * @param colorCapturado color de la ficha capturada, o null si no hubo captura
 * @param fichaCapturada número de la ficha capturada, o 0 si no hubo captura
 */
record Movimiento(ColorFicha color, int ficha, int desde, int hasta,
        ColorFicha colorCapturado, int fichaCapturada) {

    boolean salioDeCasa() {
        return desde == Tablero.EN_CASA;
    }

    boolean huboCaptura() {
        return colorCapturado != null;
    }

    boolean llegoAMeta() {
        return hasta == Tablero.META;
    }
}
