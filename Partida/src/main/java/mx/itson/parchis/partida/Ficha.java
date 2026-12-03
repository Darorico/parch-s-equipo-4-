package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

/**
 * Una de las cuatro fichas de un jugador. Se identifica por su color y su número (1 a 4),
 * que es lo que se dibuja encima de la ficha en el tablero.
 *
 * <h2>Dónde está la ficha: el avance</h2>
 * En lugar de guardar la casilla del tablero, la ficha guarda cuántas casillas lleva
 * desde la salida de su color. Así las reglas son iguales para los cuatro colores:
 * <ul>
 *   <li>{@link Tablero#EN_CASA} (-1): está en su casa.</li>
 *   <li>0 a {@link Tablero#ENTRADA_PASILLO} (63): está en el recorrido; 0 es su salida.</li>
 *   <li>64 a 70: está en el pasillo de su color.</li>
 *   <li>{@link Tablero#META} (71): llegó a la meta.</li>
 * </ul>
 * La casilla real del recorrido la calcula {@link Tablero#casillaDelRecorrido}.
 */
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
