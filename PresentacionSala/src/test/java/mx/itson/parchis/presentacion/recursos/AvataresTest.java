package mx.itson.parchis.presentacion.recursos;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AvataresTest {

    @Test
    void estanLasImagenesDeTodosLosAvatares() {
        for (int i = 0; i < Avatares.TOTAL; i++) {
            assertTrue(Avatares.existe(i), "Falta src/main/resources/avatares/avatar" + i + ".png");
        }
    }

    @Test
    void unAvatarQueNoExisteNoTruenaYDevuelveImagenDeRelleno() {
        assertNotNull(Avatares.imagen(99));
        assertNotNull(Avatares.imagen(-1));
    }
}
