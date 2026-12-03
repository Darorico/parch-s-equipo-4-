package mx.itson.parchis.sala.mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.SalaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del CU-02 Iniciar partida sobre el mock: una por flujo.
 */
class IniciarPartidaMockTest {

    private FachadaSalaMock fachada;

    @BeforeEach
    void setUp() throws SalaException {
        fachada = new FachadaSalaMock();
        fachada.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
    }

    @Test
    void iniciaConDosJugadoresListosFlujoNormal() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));

        fachada.confirmarListo("Ana");
        assertNull(fachada.obtenerInicioPartida());
        fachada.confirmarListo("Beto");

        assertNotNull(fachada.obtenerInicioPartida());
        assertEquals(2, fachada.obtenerInicioPartida().getOrdenTurnos().size());
        assertEquals(2, fachada.obtenerJugadoresListos().size());
    }

    @Test
    void conUnSoloJugadorNoIniciaA3() throws SalaException {
        fachada.confirmarListo("Ana");

        assertNull(fachada.obtenerInicioPartida());
        assertEquals(1, fachada.obtenerJugadoresListos().size());
    }

    @Test
    void noIniciaSiFaltaAlguienPorConfirmar() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        fachada.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3));

        fachada.confirmarListo("Ana");
        fachada.confirmarListo("Beto");

        assertNull(fachada.obtenerInicioPartida());
    }

    @Test
    void fallaSiQuienConfirmaNoEstaRegistradoA1() {
        SalaException e = assertThrows(SalaException.class, () -> fachada.confirmarListo("Zoe"));

        assertEquals(SalaException.Motivo.NO_REGISTRADO, e.getMotivo());
    }

    @Test
    void fallaSiLaPartidaYaInicioA2() throws SalaException {
        fachada.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        fachada.confirmarListo("Ana");
        fachada.confirmarListo("Beto");

        SalaException listo = assertThrows(SalaException.class, () -> fachada.confirmarListo("Ana"));
        SalaException registro = assertThrows(SalaException.class,
                () -> fachada.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3)));

        assertEquals(SalaException.Motivo.PARTIDA_INICIADA, listo.getMotivo());
        assertEquals(SalaException.Motivo.PARTIDA_INICIADA, registro.getMotivo());
    }

    @Test
    void losTurnosVanEnSentidoHorario() throws SalaException {
        // Random con semilla fija: el primero del orden horario sale de nextInt(4).
        FachadaSalaMock sala = new FachadaSalaMock(new Random(1));
        sala.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        sala.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        sala.registrarJugador(new JugadorDTO("Carla", ColorFicha.VERDE, 3));
        sala.registrarJugador(new JugadorDTO("Dani", ColorFicha.AMARILLO, 4));
        for (String n : List.of("Ana", "Beto", "Carla", "Dani")) {
            sala.confirmarListo(n);
        }

        List<ColorFicha> horario = List.of(ColorFicha.ROJO, ColorFicha.VERDE, ColorFicha.AMARILLO, ColorFicha.AZUL);
        List<ColorFicha> colores = sala.obtenerInicioPartida().getOrdenTurnos().stream()
                .map(JugadorDTO::getColor).toList();
        int inicio = horario.indexOf(colores.get(0));
        for (int i = 0; i < colores.size(); i++) {
            assertEquals(horario.get((inicio + i) % horario.size()), colores.get(i));
        }
    }

    @Test
    void quienEmpiezaSeEligeAlAzar() throws SalaException {
        Set<String> primeros = new HashSet<>();
        Random azar = new Random(2026);
        for (int partida = 0; partida < 40; partida++) {
            FachadaSalaMock sala = new FachadaSalaMock(azar);
            sala.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
            sala.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
            sala.confirmarListo("Ana");
            sala.confirmarListo("Beto");
            primeros.add(sala.obtenerInicioPartida().getJugadorInicial().getNombre());
        }

        assertEquals(Set.of("Ana", "Beto"), primeros);
    }
}
