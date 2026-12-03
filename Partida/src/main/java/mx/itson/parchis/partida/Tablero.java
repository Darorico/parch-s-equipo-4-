package mx.itson.parchis.partida;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * El tablero en cruz y las fichas que hay en él. Dice a dónde puede llegar una ficha con
 * el valor del dado y la mueve (CU-05 Liberar ficha, CU-06 Mover ficha, CU-07 Capturar
 * ficha y CU-08 Bloquear camino). No sabe de turnos: eso lo lleva {@link Partida}.
 *
 * <h2>Forma del tablero</h2>
 * El recorrido tiene 68 casillas (0 a 67) y las fichas avanzan en sentido antihorario,
 * igual que el tablero de la Unidad I. Cada color sale de su casilla de salida, da la vuelta
 * y, 5 casillas antes de volver a su salida, entra a su pasillo de 7 casillas que llega a su
 * meta. Desde la salida son 63 casillas de recorrido, 7 de pasillo y 1 de meta.
 *
 * <h2>Reglas (Proyecto_Parchis.pdf, "Mecánica del juego")</h2>
 * <ul>
 *   <li>Con un 5 puede sacar una ficha de su casa a su salida (no es obligatorio).</li>
 *   <li>Si cae sobre una ficha rival, esa ficha regresa a su casa.</li>
 *   <li>Para entrar a la meta hace falta el número exacto.</li>
 * </ul>
 *
 * <h2>Decisiones nuestras (el PDF no las detalla)</h2>
 * <ul>
 *   <li>Bloquear camino: dos fichas del mismo color en una casilla del recorrido forman una
 *       barrera. Ninguna ficha rival puede pasar por ella ni caer en ella.</li>
 *   <li>En una casilla caben máximo dos fichas, salvo en la meta.</li>
 *   <li>No hay casillas seguras ni premios por capturar o por llegar a la meta,
 *       porque el PDF no los menciona.</li>
 * </ul>
 */
final class Tablero {

    static final int CASILLAS_RECORRIDO = 68;
    static final int CASILLAS_PASILLO = 7;
    static final int FICHAS_POR_JUGADOR = 4;
    /** Valor del dado con el que se puede sacar una ficha de la casa. */
    static final int VALOR_PARA_SALIR = 5;
    /** Máximo de fichas en una casilla; dos del mismo color son una barrera. */
    static final int MAXIMO_POR_CASILLA = 2;

    /** Avance de una ficha que está en su casa. */
    static final int EN_CASA = -1;
    /** Avance de la última casilla del recorrido antes del pasillo. */
    static final int ENTRADA_PASILLO = CASILLAS_RECORRIDO - 5;
    /** Avance de la meta. */
    static final int META = ENTRADA_PASILLO + CASILLAS_PASILLO + 1;
    /** Resultado de {@link #avanceDestino} cuando la ficha no se puede mover. */
    static final int NO_SE_PUEDE = -2;

    /** Casilla del recorrido donde sale cada color (la misma numeración de la Unidad I). */
    private static final Map<ColorFicha, Integer> SALIDAS = Map.of(
            ColorFicha.ROJO, 4,
            ColorFicha.AZUL, 21,
            ColorFicha.AMARILLO, 38,
            ColorFicha.VERDE, 55);

    private final List<Ficha> fichas = new ArrayList<>();

    /** Crea las cuatro fichas de cada color que juega, todas en su casa. */
    Tablero(List<ColorFicha> colores) {
        for (ColorFicha color : colores) {
            for (int numero = 1; numero <= FICHAS_POR_JUGADOR; numero++) {
                fichas.add(new Ficha(color, numero));
            }
        }
    }

    static int salidaDe(ColorFicha color) {
        return SALIDAS.get(color);
    }

    /** Casilla del recorrido (0 a 67) donde queda una ficha de ese color con ese avance. */
    static int casillaDelRecorrido(ColorFicha color, int avance) {
        return (salidaDe(color) + avance) % CASILLAS_RECORRIDO;
    }

    Ficha ficha(ColorFicha color, int numero) {
        return fichas.stream()
                .filter(f -> f.getColor() == color && f.getNumero() == numero)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe la ficha " + color + " " + numero));
    }

    List<Ficha> fichasDe(ColorFicha color) {
        return fichas.stream().filter(f -> f.getColor() == color).toList();
    }

    List<Ficha> getFichas() {
        return List.copyOf(fichas);
    }

    int fichasEnMeta(ColorFicha color) {
        return (int) fichasDe(color).stream().filter(Ficha::enMeta).count();
    }

    /** Fichas que están en esa casilla del recorrido, de cualquier color. */
    List<Ficha> fichasEnCasilla(int casilla) {
        return fichas.stream()
                .filter(f -> f.enRecorrido() && casillaDelRecorrido(f.getColor(), f.getAvance()) == casilla)
                .toList();
    }

    /** CU-08: hay dos fichas de otro color en esa casilla del recorrido. */
    boolean hayBarreraRival(int casilla, ColorFicha color) {
        List<Ficha> ahi = fichasEnCasilla(casilla);
        return ahi.size() >= MAXIMO_POR_CASILLA && ahi.get(0).getColor() != color;
    }

    /**
     * A qué avance llegaría la ficha con ese valor del dado.
     *
     * @return el avance de llegada, o {@link #NO_SE_PUEDE} si la ficha no se puede mover
     */
    int avanceDestino(Ficha ficha, int valor) {
        if (ficha.enMeta()) {
            return NO_SE_PUEDE;
        }
        if (ficha.enCasa()) {
            // CU-05: solo sale con un 5, a su salida.
            return valor == VALOR_PARA_SALIR && puedeLlegar(ficha, 0) ? 0 : NO_SE_PUEDE;
        }
        int destino = ficha.getAvance() + valor;
        if (destino > META) {
            return NO_SE_PUEDE; // a la meta se entra con el número exacto
        }
        // CU-08: no puede pasar por una barrera rival.
        int ultimaDePaso = Math.min(destino - 1, ENTRADA_PASILLO);
        for (int avance = ficha.getAvance() + 1; avance <= ultimaDePaso; avance++) {
            if (hayBarreraRival(casillaDelRecorrido(ficha.getColor(), avance), ficha.getColor())) {
                return NO_SE_PUEDE;
            }
        }
        return puedeLlegar(ficha, destino) ? destino : NO_SE_PUEDE;
    }

    boolean puedeMoverse(Ficha ficha, int valor) {
        return avanceDestino(ficha, valor) != NO_SE_PUEDE;
    }

    /** Fichas de ese color que se pueden mover con ese valor del dado. */
    List<Ficha> fichasQueSePuedenMover(ColorFicha color, int valor) {
        return fichasDe(color).stream().filter(f -> puedeMoverse(f, valor)).toList();
    }

    /**
     * Mueve la ficha y, si cae sobre una rival, la regresa a su casa (CU-07).
     *
     * @throws IllegalArgumentException si la ficha no se puede mover con ese valor
     */
    Movimiento mover(Ficha ficha, int valor) {
        int destino = avanceDestino(ficha, valor);
        if (destino == NO_SE_PUEDE) {
            throw new IllegalArgumentException("La ficha " + ficha.getColor() + " " + ficha.getNumero()
                    + " no se puede mover con un " + valor);
        }
        Ficha capturada = null;
        if (destino <= ENTRADA_PASILLO) {
            int casilla = casillaDelRecorrido(ficha.getColor(), destino);
            capturada = fichasEnCasilla(casilla).stream()
                    .filter(f -> f.getColor() != ficha.getColor())
                    .findFirst()
                    .orElse(null);
        }
        int desde = ficha.getAvance();
        ficha.setAvance(destino);
        if (capturada == null) {
            return new Movimiento(ficha.getColor(), ficha.getNumero(), desde, destino, null, 0);
        }
        capturada.setAvance(EN_CASA);
        return new Movimiento(ficha.getColor(), ficha.getNumero(), desde, destino,
                capturada.getColor(), capturada.getNumero());
    }

    /** La casilla de llegada no tiene una barrera rival ni dos fichas propias. */
    private boolean puedeLlegar(Ficha ficha, int destino) {
        if (destino == META) {
            return true;
        }
        if (destino > ENTRADA_PASILLO) {
            // En el pasillo solo hay fichas de su color.
            long propias = fichasDe(ficha.getColor()).stream().filter(f -> f.getAvance() == destino).count();
            return propias < MAXIMO_POR_CASILLA;
        }
        int casilla = casillaDelRecorrido(ficha.getColor(), destino);
        if (hayBarreraRival(casilla, ficha.getColor())) {
            return false;
        }
        long propias = fichasEnCasilla(casilla).stream().filter(f -> f.getColor() == ficha.getColor()).count();
        return propias < MAXIMO_POR_CASILLA;
    }
}
