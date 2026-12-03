package mx.itson.parchis.sala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mx.itson.parchis.dtos.ColorFicha;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del CU-02 Iniciar partida en la entidad Sala y en ReglaInicioPartida (sin red).
 */
class IniciarPartidaTest {

    private static Jugador jugador(String nombre, ColorFicha color, long hora) {
        return new Jugador(nombre, color, 1, Instant.ofEpochMilli(hora), "pc1");
    }

    private static List<String> nombres(List<Jugador> jugadores) {
        return jugadores.stream().map(Jugador::getNombre).toList();
    }

    /** Sala con Ana (rojo), Beto (azul) y Carla (verde), en ese orden de registro. */
    private static Sala salaDeTres() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));
        sala.agregarJugador(jugador("Beto", ColorFicha.AZUL, 200));
        sala.agregarJugador(jugador("Carla", ColorFicha.VERDE, 300));
        return sala;
    }

    // ---------- Condicion de inicio ----------

    @Test
    void noIniciaConUnSoloJugadorAunqueEsteListo() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));

        boolean inicio = sala.confirmarListo("Ana", 7);

        assertFalse(inicio);
        assertFalse(sala.partidaIniciada());
        assertTrue(sala.estaListo("Ana"));
    }

    @Test
    void noIniciaMientrasFalteAlguienPorConfirmar() {
        Sala sala = salaDeTres();

        sala.confirmarListo("Ana", 1);
        boolean inicio = sala.confirmarListo("Beto", 2);

        assertFalse(inicio);
        assertFalse(sala.partidaIniciada());
        assertEquals(List.of("Ana", "Beto"), nombres(sala.getJugadoresListos()));
    }

    @Test
    void iniciaConDosJugadoresListos() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));
        sala.agregarJugador(jugador("Beto", ColorFicha.AZUL, 200));

        sala.confirmarListo("Ana", 4);
        boolean inicio = sala.confirmarListo("beto", 9);

        assertTrue(inicio);
        assertEquals(2, sala.getOrdenTurnos().size());
    }

    @Test
    void conLaSalaLlenaIniciaSolaCuandoElUltimoConfirma() {
        Sala sala = salaDeTres();
        sala.agregarJugador(jugador("Dani", ColorFicha.AMARILLO, 400));
        sala.confirmarListo("Ana", 1);
        sala.confirmarListo("Beto", 2);
        sala.confirmarListo("Carla", 3);

        boolean inicio = sala.confirmarListo("Dani", 4);

        assertTrue(inicio);
        assertEquals(4, sala.getOrdenTurnos().size());
    }

    @Test
    void confirmarDosVecesNoCambiaNada() {
        Sala sala = salaDeTres();
        sala.confirmarListo("Ana", 5);
        sala.confirmarListo("Ana", 5);

        assertEquals(List.of("Ana"), nombres(sala.getJugadoresListos()));
    }

    @Test
    void siDosConfirmacionesDelMismoNombreChocanSeQuedaLaMenorEnCualquierOrden() {
        Sala a = salaDeTres();
        a.confirmarListo("Ana", 8);
        a.confirmarListo("Ana", 3);
        Sala b = salaDeTres();
        b.confirmarListo("Ana", 3);
        b.confirmarListo("Ana", 8);

        assertEquals(a.getListos(), b.getListos());
    }

    // ---------- Sala cerrada al iniciar ----------

    @Test
    void alIniciarLaSalaSeCierraParaNuevosRegistros() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));
        sala.agregarJugador(jugador("Beto", ColorFicha.AZUL, 200));
        sala.confirmarListo("Ana", 1);
        sala.confirmarListo("Beto", 2);

        boolean entro = sala.agregarJugador(jugador("Carla", ColorFicha.VERDE, 300));

        assertFalse(entro);
        assertEquals(List.of("Ana", "Beto"), nombres(sala.getJugadores()));
    }

    @Test
    void despuesDeIniciarNoSeAceptanMasConfirmaciones() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));
        sala.agregarJugador(jugador("Beto", ColorFicha.AZUL, 200));
        sala.confirmarListo("Ana", 1);
        sala.confirmarListo("Beto", 2);
        List<Jugador> orden = sala.getOrdenTurnos();

        assertFalse(sala.confirmarListo("Ana", 99));
        assertEquals(orden, sala.getOrdenTurnos());
    }

    // ---------- Orden de turnos y azar ----------

    @Test
    void losTurnosVanEnSentidoHorario() {
        // Rojo, verde, amarillo y azul es el sentido horario del tablero.
        Sala sala = salaDeTres();
        sala.agregarJugador(jugador("Dani", ColorFicha.AMARILLO, 400));

        List<Jugador> orden = ReglaInicioPartida.ordenDeTurnos(sala.getJugadores(), 0);

        assertEquals(List.of("Ana", "Carla", "Dani", "Beto"), nombres(orden));
    }

    @Test
    void elOrdenHorarioSeRespetaEmpieceQuienEmpiece() {
        List<Jugador> jugadores = salaDeTres().getJugadores();

        // Horario: Ana (rojo), Carla (verde), Beto (azul)
        assertEquals(List.of("Ana", "Carla", "Beto"), nombres(ReglaInicioPartida.ordenDeTurnos(jugadores, 0)));
        assertEquals(List.of("Carla", "Beto", "Ana"), nombres(ReglaInicioPartida.ordenDeTurnos(jugadores, 1)));
        assertEquals(List.of("Beto", "Ana", "Carla"), nombres(ReglaInicioPartida.ordenDeTurnos(jugadores, 2)));
        assertEquals(List.of("Beto", "Ana", "Carla"), nombres(ReglaInicioPartida.ordenDeTurnos(jugadores, -1)));
    }

    @Test
    void cualquierJugadorPuedeEmpezar() {
        // Con distintos numeros al azar, cada uno de los jugadores llega a empezar alguna vez.
        Set<String> primeros = new HashSet<>();
        for (int azar = 0; azar < 30; azar++) {
            Sala sala = salaDeTres();
            sala.confirmarListo("Ana", azar);
            sala.confirmarListo("Beto", 7);
            sala.confirmarListo("Carla", 13);
            primeros.add(sala.getOrdenTurnos().get(0).getNombre());
        }

        assertEquals(Set.of("Ana", "Beto", "Carla"), primeros);
    }

    @Test
    void conLasMismasConfirmacionesTodosEligenAlMismoSinImportarElOrden() {
        Sala a = salaDeTres();
        a.confirmarListo("Ana", 11);
        a.confirmarListo("Beto", -40);
        a.confirmarListo("Carla", 2_000_000_000);
        Sala b = salaDeTres();
        b.confirmarListo("Carla", 2_000_000_000);
        b.confirmarListo("Ana", 11);
        b.confirmarListo("Beto", -40);

        assertEquals(nombres(a.getOrdenTurnos()), nombres(b.getOrdenTurnos()));
    }

    // ---------- Aviso de inicio de otro peer ----------

    @Test
    void adoptaElInicioQueAvisaOtroPeer() {
        Sala sala = salaDeTres();

        boolean inicio = sala.adoptarInicio(List.of("Carla", "Beto", "Ana"));

        assertTrue(inicio);
        assertEquals(List.of("Carla", "Beto", "Ana"), nombres(sala.getOrdenTurnos()));
    }

    @Test
    void siElAvisoNoIncluyeAUnJugadorEseJugadorSaleDeLaSala() {
        // Aqui alcanzo a llegar Carla, pero los demas peers ya habian iniciado sin ella.
        Sala sala = salaDeTres();

        sala.adoptarInicio(List.of("Beto", "Ana"));

        assertEquals(List.of("Ana", "Beto"), nombres(sala.getJugadores()));
    }

    @Test
    void siFaltaUnRegistroElAvisoEsperaAQueLlegue() {
        Sala sala = new Sala();
        sala.agregarJugador(jugador("Ana", ColorFicha.ROJO, 100));

        assertFalse(sala.adoptarInicio(List.of("Beto", "Ana")));
        assertNull(sala.getOrdenTurnos());

        sala.agregarJugador(jugador("Beto", ColorFicha.AZUL, 200));

        assertEquals(List.of("Beto", "Ana"), nombres(sala.getOrdenTurnos()));
    }

    // ---------- Mensajes de red ----------

    @Test
    void laConfirmacionViajaPorLaRedSinCambios() {
        ListoRed original = new ListoRed("Jose; Maria", -123456);

        assertEquals(original, ListoRed.deTexto(original.aTexto()));
    }

    @Test
    void elAvisoDeInicioViajaPorLaRedSinCambios() {
        InicioRed original = new InicioRed(List.of("Ana, la de rojo", "Beto;2"));

        assertEquals(original, InicioRed.deTexto(original.aTexto()));
    }

    @Test
    void ignoraMensajesQueNoSonDelCu02() {
        assertNull(ListoRed.deTexto("hola"));
        assertNull(ListoRed.deTexto("LISTO;Ana;uno"));
        assertNull(ListoRed.deTexto("LISTO;;5"));
        assertNull(InicioRed.deTexto("INICIO;"));
        assertNull(InicioRed.deTexto("INICIO;Ana,,Beto"));
        assertNull(InicioRed.deTexto("REGISTRO;Ana;ROJO;1;5;abc"));
    }
}
