package mx.itson.parchis.partida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.FichaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.partida.PartidaException;
import mx.itson.parchis.p2p.IReceptorMensajes;
import mx.itson.parchis.p2p.Mensaje;
import mx.itson.parchis.p2p.Peer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FachadaPartidaTest {

    private static final long ESPERA_MS = 3000;
    private static final List<JugadorDTO> ORDEN = List.of(
            new JugadorDTO("Ana", ColorFicha.ROJO, 1),
            new JugadorDTO("Beto", ColorFicha.VERDE, 2));

    private final List<Peer> peers = new ArrayList<>();

    @AfterEach
    void cerrar() {
        peers.forEach(Peer::detener);
    }

    private static IntSupplier dado(Integer... valores) {
        Deque<Integer> cola = new ArrayDeque<>(List.of(valores));
        return cola::pop;
    }

    private static FichaDTO ficha(EstadoPartidaDTO estado, ColorFicha color, int numero) {
        return estado.fichas().stream()
                .filter(f -> f.color() == color && f.numero() == numero)
                .findFirst()
                .orElseThrow();
    }

    private Peer peer() throws IOException {
        Peer peer = new Peer("p" + peers.size(), 0, new IReceptorMensajes() {
            @Override
            public void mensajeRecibido(Mensaje mensaje) {
            }

            @Override
            public void peerConectado(String direccion) {
            }

            @Override
            public void peerDesconectado(String direccion) {
            }
        });
        peer.iniciar();
        peers.add(peer);
        return peer;
    }

    private static void esperar(BooleanSupplier condicion, String error) throws InterruptedException {
        long limite = System.currentTimeMillis() + ESPERA_MS;
        while (!condicion.getAsBoolean()) {
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError(error);
            }
            Thread.sleep(20);
        }
    }

    @Test
    void alEmpezarSoloPuedeTirarQuienTieneElPrimerTurno() {
        FachadaPartida ana = new FachadaPartida(ORDEN, ColorFicha.ROJO, dado());
        FachadaPartida beto = new FachadaPartida(ORDEN, ColorFicha.VERDE, dado());

        assertTrue(ana.obtenerEstado().puedoTirar());
        assertTrue(ana.obtenerEstado().esMiTurno());
        assertFalse(beto.obtenerEstado().puedoTirar());
        assertThrows(PartidaException.class, beto::lanzarDado);
        assertEquals(8, ana.obtenerEstado().fichas().size());
    }

    @Test
    void conUnCincoMarcaLasFichasQueSePuedenMover() throws Exception {
        FachadaPartida ana = new FachadaPartida(ORDEN, ColorFicha.ROJO, dado(5));

        ana.lanzarDado();

        EstadoPartidaDTO estado = ana.obtenerEstado();
        assertEquals(5, estado.ultimoValor());
        assertEquals(List.of(1, 2, 3, 4), estado.fichasQuePuedoMover());
        assertFalse(estado.puedoTirar());
        assertThrows(PartidaException.class, ana::lanzarDado);
    }

    @Test
    void noSePuedeMoverUnaFichaQueNoTieneMovimiento() throws Exception {
        FachadaPartida ana = new FachadaPartida(ORDEN, ColorFicha.ROJO, dado(5));

        assertThrows(PartidaException.class, () -> ana.moverFicha(1));
        ana.lanzarDado();
        assertThrows(PartidaException.class, () -> ana.moverFicha(7));
    }

    @Test
    void losEventosQueLleganDesordenadosSeAplicanEnOrden() {
        FachadaPartida beto = new FachadaPartida(ORDEN, ColorFicha.VERDE, dado());

        beto.recibir(new EventoPartida(1, EventoPartida.MOVER, ColorFicha.ROJO, 2));
        assertTrue(ficha(beto.obtenerEstado(), ColorFicha.ROJO, 2).enCasa());

        beto.recibir(new EventoPartida(0, EventoPartida.DADO, ColorFicha.ROJO, 5));

        EstadoPartidaDTO estado = beto.obtenerEstado();
        assertEquals(0, ficha(estado, ColorFicha.ROJO, 2).avance());
        assertEquals(4, ficha(estado, ColorFicha.ROJO, 2).casilla());
        assertEquals(ColorFicha.VERDE, estado.turno());
        assertTrue(estado.puedoTirar());
    }

    @Test
    void laTiradaYElMovimientoLleganALaOtraComputadora() throws Exception {
        Peer pc1 = peer();
        Peer pc2 = peer();
        pc2.conectar("localhost", pc1.getPuerto());
        FachadaPartida ana = new FachadaPartida(ORDEN, ColorFicha.ROJO, dado(5));
        FachadaPartida beto = new FachadaPartida(ORDEN, ColorFicha.VERDE, dado(3));
        ana.conectarRed(pc1);
        beto.conectarRed(pc2);

        ana.lanzarDado();
        ana.moverFicha(1);

        esperar(() -> beto.obtenerEstado().esMiTurno(), "el movimiento de Ana no llegó a Beto");
        assertEquals(0, ficha(beto.obtenerEstado(), ColorFicha.ROJO, 1).avance());

        beto.lanzarDado();

        esperar(() -> ana.obtenerEstado().esMiTurno(), "la tirada de Beto no llegó a Ana");
        assertEquals(3, ana.obtenerEstado().ultimoValor());
        assertEquals(ana.obtenerEstado().fichas(), beto.obtenerEstado().fichas());
    }

    @Test
    void quienAbreElTableroTardeRecibeLoQueYaSeJugo() throws Exception {
        Peer pc1 = peer();
        Peer pc2 = peer();
        pc2.conectar("localhost", pc1.getPuerto());
        FachadaPartida ana = new FachadaPartida(ORDEN, ColorFicha.ROJO, dado(5));
        ana.conectarRed(pc1);
        ana.lanzarDado();
        ana.moverFicha(3);

        FachadaPartida beto = new FachadaPartida(ORDEN, ColorFicha.VERDE, dado());
        beto.conectarRed(pc2);

        esperar(() -> beto.obtenerEstado().esMiTurno(), "Beto no recibió lo que ya se había jugado");
        assertEquals(0, ficha(beto.obtenerEstado(), ColorFicha.ROJO, 3).avance());
    }
}
