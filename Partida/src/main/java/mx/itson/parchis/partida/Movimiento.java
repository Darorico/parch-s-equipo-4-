package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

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
