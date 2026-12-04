package mx.itson.parchis.fabricarsala;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import mx.itson.parchis.bos.PerfilBO;
import mx.itson.parchis.daos.IPerfilDAO;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.partida.IFachadaPartida;
import mx.itson.parchis.p2p.FachadaComunicacion;
import mx.itson.parchis.sala.FachadaSala;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FabricaPartidaTest {

    private static final long ESPERA_MS = 3000;

    private final List<FachadaSala> salas = new ArrayList<>();

    @AfterEach
    void cerrar() {
        salas.forEach(s -> s.getComunicacion().detener());
    }

    private FachadaSala sala(FachadaSala... conectarA) throws Exception {
        FachadaSala sala = new FachadaSala(new PerfilBO(new PerfilDAOEnMemoria()));
        List<String> direcciones = new ArrayList<>();
        for (FachadaSala otra : conectarA) {
            direcciones.add("127.0.0.1:" + ((FachadaComunicacion) otra.getComunicacion()).getPuerto());
        }
        sala.conectarRed(FabricaComunicacion.crear(0, direcciones));
        salas.add(sala);
        return sala;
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
    void despuesDelListoSeJuegaLaMismaPartidaEnLasDosComputadoras() throws Exception {
        FachadaSala pc1 = sala();
        FachadaSala pc2 = sala(pc1);
        JugadorDTO ana = pc1.registrarJugador(new JugadorDTO("Ana", ColorFicha.ROJO, 1));
        JugadorDTO beto = pc2.registrarJugador(new JugadorDTO("Beto", ColorFicha.AZUL, 2));
        esperar(() -> pc1.obtenerJugadores().size() == 2 && pc2.obtenerJugadores().size() == 2,
                "los registros no llegaron");
        pc1.confirmarListo("Ana");
        pc2.confirmarListo("Beto");
        esperar(() -> pc1.obtenerInicioPartida() != null && pc2.obtenerInicioPartida() != null,
                "la partida no inició");

        IFachadaPartida partida1 = FabricaPartida.crearFachada(pc1, pc1.obtenerInicioPartida(), ana);
        IFachadaPartida partida2 = FabricaPartida.crearFachada(pc2, pc2.obtenerInicioPartida(), beto);
        assertEquals(partida1.obtenerEstado().turno(), partida2.obtenerEstado().turno());

        IFachadaPartida enTurno = partida1.obtenerEstado().esMiTurno() ? partida1 : partida2;
        IFachadaPartida otro = enTurno == partida1 ? partida2 : partida1;
        enTurno.lanzarDado();
        EstadoPartidaDTO trasTirar = enTurno.obtenerEstado();
        if (!trasTirar.fichasQuePuedoMover().isEmpty()) {
            enTurno.moverFicha(trasTirar.fichasQuePuedoMover().get(0));
        }

        EstadoPartidaDTO esperado = enTurno.obtenerEstado();
        esperar(() -> otro.obtenerEstado().fichas().equals(esperado.fichas())
                && otro.obtenerEstado().turno() == esperado.turno()
                && otro.obtenerEstado().ultimoValor() == esperado.ultimoValor(),
                "la otra computadora no vio la misma jugada");
        assertTrue(esperado.ultimoValor() >= 1 && esperado.ultimoValor() <= 6);
    }

    private static final class PerfilDAOEnMemoria implements IPerfilDAO {

        private final Map<String, JugadorDTO> perfiles = new HashMap<>();

        @Override
        public void insertar(JugadorDTO perfil) {
            perfiles.put(perfil.getNombre(), perfil);
        }

        @Override
        public boolean actualizar(JugadorDTO perfil) {
            return perfiles.replace(perfil.getNombre(), perfil) != null;
        }

        @Override
        public boolean eliminar(String nombre) {
            return perfiles.remove(nombre) != null;
        }

        @Override
        public JugadorDTO buscarPorNombre(String nombre) {
            return perfiles.get(nombre);
        }

        @Override
        public List<JugadorDTO> listar() {
            return new ArrayList<>(perfiles.values());
        }
    }
}
