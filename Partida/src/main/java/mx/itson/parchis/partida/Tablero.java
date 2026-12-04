package mx.itson.parchis.partida;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * Bloquear camino: dos fichas del mismo color en una casilla forman una barrera
 * que ninguna ficha rival puede pasar ni ocupar.
 */
final class Tablero {

    static final int CASILLAS_RECORRIDO = 68;
    static final int CASILLAS_PASILLO = 7;
    static final int FICHAS_POR_JUGADOR = 4;
    static final int VALOR_PARA_SALIR = 5;
    static final int MAXIMO_POR_CASILLA = 2;

    static final int EN_CASA = -1;
    static final int ENTRADA_PASILLO = CASILLAS_RECORRIDO - 5;
    static final int META = ENTRADA_PASILLO + CASILLAS_PASILLO + 1;
    static final int NO_SE_PUEDE = -2;

    private static final Map<ColorFicha, Integer> SALIDAS = Map.of(
            ColorFicha.ROJO, 4,
            ColorFicha.AZUL, 21,
            ColorFicha.AMARILLO, 38,
            ColorFicha.VERDE, 55);

    private final List<Ficha> fichas = new ArrayList<>();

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

    /** CU-04: el jugador abandono; sus fichas salen del tablero. */
    void quitarFichas(ColorFicha color) {
        fichas.removeIf(f -> f.getColor() == color);
    }

    List<Ficha> getFichas() {
        return List.copyOf(fichas);
    }

    int fichasEnMeta(ColorFicha color) {
        return (int) fichasDe(color).stream().filter(Ficha::enMeta).count();
    }

    List<Ficha> fichasEnCasilla(int casilla) {
        return fichas.stream()
                .filter(f -> f.enRecorrido() && casillaDelRecorrido(f.getColor(), f.getAvance()) == casilla)
                .toList();
    }

    boolean hayBarreraRival(int casilla, ColorFicha color) {
        List<Ficha> ahi = fichasEnCasilla(casilla);
        return ahi.size() >= MAXIMO_POR_CASILLA && ahi.get(0).getColor() != color;
    }

    int avanceDestino(Ficha ficha, int valor) {
        if (ficha.enMeta()) {
            return NO_SE_PUEDE;
        }
        if (ficha.enCasa()) {
            return valor == VALOR_PARA_SALIR && puedeLlegar(ficha, 0) ? 0 : NO_SE_PUEDE;
        }
        int destino = ficha.getAvance() + valor;
        if (destino > META) {
            return NO_SE_PUEDE;
        }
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

    List<Ficha> fichasQueSePuedenMover(ColorFicha color, int valor) {
        return fichasDe(color).stream().filter(f -> puedeMoverse(f, valor)).toList();
    }

    Movimiento mover(Ficha ficha, int valor) {
        int destino = avanceDestino(ficha, valor);
        if (destino == NO_SE_PUEDE) {
            throw new IllegalArgumentException("La ficha " + ficha.getNumero() + " no se puede mover con un " + valor);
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

    private boolean puedeLlegar(Ficha ficha, int destino) {
        if (destino == META) {
            return true;
        }
        if (destino > ENTRADA_PASILLO) {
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
