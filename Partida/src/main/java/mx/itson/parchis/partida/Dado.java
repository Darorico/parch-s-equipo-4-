package mx.itson.parchis.partida;

import java.util.Random;

/**
 * Dado virtual del CU-04 Lanzar dado: da un número del 1 al 6.
 *
 * Solo lo lanza el peer del jugador en turno; el valor que sale se manda a los demás peers,
 * que lo aplican con {@link Partida#lanzarDado} sin volver a tirar. Así todos ven el mismo valor.
 */
final class Dado {

    static final int CARAS = 6;

    private final Random azar;

    Dado() {
        this(new Random());
    }

    /** Para las pruebas: con la misma semilla salen siempre los mismos valores. */
    Dado(Random azar) {
        this.azar = azar;
    }

    int lanzar() {
        return azar.nextInt(CARAS) + 1;
    }
}
