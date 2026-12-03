package mx.itson.parchis.partida;

import java.util.Random;

final class Dado {

    static final int CARAS = 6;

    private final Random azar;

    Dado() {
        this(new Random());
    }

    Dado(Random azar) {
        this.azar = azar;
    }

    int lanzar() {
        return azar.nextInt(CARAS) + 1;
    }
}
