package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

final class Ficha {

    private final ColorFicha color;
    private final int numero;
    private int avance = Tablero.EN_CASA;

    Ficha(ColorFicha color, int numero) {
        this.color = color;
        this.numero = numero;
    }

    ColorFicha getColor() {
        return color;
    }

    int getNumero() {
        return numero;
    }

    int getAvance() {
        return avance;
    }

    void setAvance(int avance) {
        this.avance = avance;
    }

    boolean enCasa() {
        return avance == Tablero.EN_CASA;
    }

    boolean enRecorrido() {
        return avance >= 0 && avance <= Tablero.ENTRADA_PASILLO;
    }

    boolean enMeta() {
        return avance == Tablero.META;
    }

    @Override
    public String toString() {
        return color + " " + numero + " (avance " + avance + ")";
    }
}
