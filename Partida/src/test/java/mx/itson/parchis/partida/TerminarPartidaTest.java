package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import mx.itson.parchis.bos.EstadisticasBO;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.FichaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import org.junit.jupiter.api.Test;

/**
 * CU-05 Terminar partida y registrar estadisticas, en una sola computadora (sin red).
 * Las jugadas del otro jugador llegan como eventos, igual que si vinieran de su computadora.
 */
class TerminarPartidaTest {

    private static final ColorFicha ROJO = ColorFicha.ROJO;
    private static final ColorFicha VERDE = ColorFicha.VERDE;
    private static final ColorFicha AZUL = ColorFicha.AZUL;
    private static final List<JugadorDTO> DOS = List.of(
            new JugadorDTO("Ana", ROJO, 1),
            new JugadorDTO("Beto", VERDE, 2));

    private final EstadisticasDAOEnMemoria base = new EstadisticasDAOEnMemoria();

    /** La partida de Ana (ROJO), que empieza; su dado siempre da 1 y nunca puede sacar ficha. */
    private FachadaPartida partidaDeAna() {
        FachadaPartida ana = new FachadaPartida(DOS, ROJO, () -> 1);
        ana.conectarEstadisticas(new EstadisticasBO(base));
        return ana;
    }

    @Test
    void siSoloQuedaElGuardaQueGano() {
        FachadaPartida ana = partidaDeAna();

        ana.solicitarAbandono(VERDE);

        assertEquals(ROJO, ana.obtenerEstado().ganador());
        assertEquals(new EstadisticasDTO("Ana", 1, 1, 0), ana.obtenerEstadisticas(ROJO));
        assertEquals(1, base.guardadas);
    }

    @Test
    void siOtroMeteSusCuatroFichasGuardaQuePerdio() {
        FachadaPartida ana = partidaDeAna();

        jugarHastaQueGaneBeto(ana);

        EstadoPartidaDTO fin = ana.obtenerEstado();
        assertEquals(VERDE, fin.ganador());
        assertEquals(4, fin.fichasEnMeta(VERDE));
        EstadisticasDTO mias = ana.obtenerEstadisticas(ROJO);
        assertEquals(new EstadisticasDTO("Ana", 1, 0, 0), mias);
        assertEquals(1, mias.perdidas());
        assertEquals(1, base.guardadas);
    }

    @Test
    void alAbandonarGuardaQueAbandonoUnaSolaVez() {
        FachadaPartida ana = partidaDeAna();

        ana.abandonarPartida();
        ana.abandonarPartida();
        // Despues la partida termina en las otras computadoras: ya no cambia su resultado.
        ana.recibir(new EventoPartida(0, EventoPartida.ABANDONO, ROJO, 0));

        assertEquals(VERDE, ana.obtenerEstado().ganador());
        assertEquals(new EstadisticasDTO("Ana", 1, 0, 1), ana.obtenerEstadisticas(ROJO));
        assertEquals(1, base.guardadas);
    }

    @Test
    void lasPartidasSeSumanALasQueYaTenia() {
        FachadaPartida primera = partidaDeAna();
        primera.solicitarAbandono(VERDE);

        FachadaPartida segunda = partidaDeAna();
        segunda.abandonarPartida();

        assertEquals(new EstadisticasDTO("Ana", 2, 1, 1), segunda.obtenerEstadisticas(ROJO));
    }

    @Test
    void mientrasNoTerminaNoSeGuardaNada() {
        FachadaPartida ana = new FachadaPartida(List.of(new JugadorDTO("Ana", ROJO, 1),
                new JugadorDTO("Beto", VERDE, 2), new JugadorDTO("Carla", AZUL, 3)), ROJO, () -> 1);
        ana.conectarEstadisticas(new EstadisticasBO(base));

        ana.solicitarAbandono(VERDE);

        assertNull(ana.obtenerEstado().ganador());
        assertNull(ana.obtenerEstadisticas(ROJO));
        assertEquals(0, base.guardadas);
    }

    @Test
    void sinBaseDeDatosLaPartidaTerminaSinEstadisticas() {
        FachadaPartida ana = new FachadaPartida(DOS, ROJO, () -> 1);

        ana.solicitarAbandono(VERDE);

        assertEquals(ROJO, ana.obtenerEstado().ganador());
        assertNull(ana.obtenerEstadisticas(ROJO));
    }

    @Test
    void siFallaLaBaseLaPartidaTerminaIgual() {
        base.fallar = true;
        FachadaPartida ana = partidaDeAna();

        ana.solicitarAbandono(VERDE);

        assertEquals(ROJO, ana.obtenerEstado().ganador());
        assertTrue(ana.obtenerEstado().mensaje().contains("gana la partida"));
        assertNull(ana.obtenerEstadisticas(ROJO));
    }

    @Test
    void guardaLasEstadisticasQueLleganDeLosDemasJugadores() {
        FachadaPartida ana = partidaDeAna();

        ana.estadisticasRecibidas(new EstadisticasRed(VERDE, 7, 3, 1));
        ana.estadisticasRecibidas(new EstadisticasRed(AZUL, 9, 9, 0)); // no juega en esta partida
        ana.estadisticasRecibidas(new EstadisticasRed(ROJO, 9, 9, 0)); // las mias son las de mi base

        assertEquals(new EstadisticasDTO("Beto", 7, 3, 1), ana.obtenerEstadisticas(VERDE));
        assertNull(ana.obtenerEstadisticas(AZUL));
        assertNull(ana.obtenerEstadisticas(ROJO));
    }

    @Test
    void lasEstadisticasViajanComoTexto() {
        EstadisticasRed e = new EstadisticasRed(VERDE, 7, 3, 1);

        assertEquals(e, EstadisticasRed.deTexto(e.aTexto()));
        assertNull(EstadisticasRed.deTexto("VERDE;7;3"));
        assertNull(EstadisticasRed.deTexto("MORADO;7;3;1"));
        assertNull(EstadisticasRed.deTexto("VERDE;siete;3;1"));
        assertNull(EstadisticasRed.deTexto("VERDE;-1;3;1"));
        assertNull(EstadisticasRed.deTexto(null));
    }

    /**
     * Beto (VERDE) saca sus fichas una por una y las lleva hasta la meta con la cuenta exacta.
     * Ana tira 1 en cada turno: nunca saca ficha, asi que no estorba ni captura.
     */
    private static void jugarHastaQueGaneBeto(FachadaPartida ana) {
        int numero = 0;
        for (int vueltas = 0; ana.obtenerEstado().ganador() == null; vueltas++) {
            assertTrue(vueltas < 1000, "la partida no termino");
            EstadoPartidaDTO estado = ana.obtenerEstado();
            if (estado.turno() == ROJO) {
                try {
                    ana.lanzarDado();
                } catch (Exception e) {
                    throw new AssertionError(e);
                }
                numero++;
                continue;
            }
            FichaDTO ficha = estado.fichas().stream()
                    .filter(f -> f.color() == VERDE && !f.enMeta())
                    .min(Comparator.comparingInt(FichaDTO::numero))
                    .orElseThrow();
            int valor = ficha.enCasa() ? 5 : Math.min(6, FichaDTO.META - ficha.avance());
            ana.recibir(new EventoPartida(numero++, EventoPartida.DADO, VERDE, valor));
            ana.recibir(new EventoPartida(numero++, EventoPartida.MOVER, VERDE, ficha.numero()));
        }
    }
}
