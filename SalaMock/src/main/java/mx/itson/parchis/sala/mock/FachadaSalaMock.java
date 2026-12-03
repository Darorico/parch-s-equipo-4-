package mx.itson.parchis.sala.mock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.interfaces.SalaException.Motivo;

/**
 * Implementación simulada del subsistema Sala. Guarda los jugadores en memoria
 * y falla en los flujos alternos del CU-01 igual que lo hará la fachada real.
 * Tambien simula el CU-02 Iniciar partida en una sola computadora.
 */
public class FachadaSalaMock implements IFachadaSala {

    /** CU-02: colores en el orden en que pasan los turnos (sentido horario sobre el tablero). */
    private static final List<ColorFicha> ORDEN_HORARIO =
            List.of(ColorFicha.ROJO, ColorFicha.VERDE, ColorFicha.AMARILLO, ColorFicha.AZUL);

    private final List<JugadorDTO> jugadores = new ArrayList<>();
    /** CU-02: nombres (en minusculas) de los jugadores que confirmaron "Listo". */
    private final Set<String> listos = new HashSet<>();
    private final Random azar;
    /** CU-02: null mientras la partida no inicia. */
    private InicioPartidaDTO inicio;

    public FachadaSalaMock() {
        this(new Random());
    }

    /** Permite fijar el azar en las pruebas para saber quien empieza. */
    public FachadaSalaMock(Random azar) {
        this.azar = azar;
    }

    @Override
    public JugadorDTO registrarJugador(JugadorDTO jugador) throws SalaException {
        // A1: falta el nombre o el color
        if (jugador == null || jugador.getNombre() == null || jugador.getNombre().isBlank()
                || jugador.getColor() == null) {
            throw new SalaException(Motivo.DATOS_INCOMPLETOS, "Escribe tu nombre y elige un color.");
        }

        // CU-02: cuando la partida inicia, la sala se cierra
        if (inicio != null) {
            throw new SalaException(Motivo.PARTIDA_INICIADA,
                    "La partida ya inicio. Ya no se pueden registrar jugadores.");
        }

        // A3: ya no cabe nadie
        if (jugadores.size() >= MAX_JUGADORES) {
            throw new SalaException(Motivo.SALA_LLENA,
                    "La sala ya está llena (" + MAX_JUGADORES + " jugadores).");
        }

        String nombre = jugador.getNombre().trim();
        for (JugadorDTO registrado : jugadores) {
            // A2: el nombre ya lo usa otro jugador
            if (registrado.getNombre().equalsIgnoreCase(nombre)) {
                throw new SalaException(Motivo.NOMBRE_REPETIDO,
                        "El nombre \"" + nombre + "\" ya está en uso. Elige otro.");
            }
            // A3: el color ya lo usa otro jugador
            if (registrado.getColor() == jugador.getColor()) {
                throw new SalaException(Motivo.COLOR_OCUPADO,
                        "El color " + jugador.getColor() + " ya está ocupado. Elige otro.");
            }
        }

        JugadorDTO nuevo = new JugadorDTO(nombre, jugador.getColor(), jugador.getAvatar());
        jugadores.add(nuevo);
        return nuevo;
    }

    @Override
    public List<JugadorDTO> obtenerJugadores() {
        return List.copyOf(jugadores);
    }

    // ---------- CU-02 Iniciar partida ----------

    @Override
    public void confirmarListo(String nombre) throws SalaException {
        // A2: la partida ya inicio
        if (inicio != null) {
            throw new SalaException(Motivo.PARTIDA_INICIADA, "La partida ya inicio.");
        }
        // A1: quien confirma no esta en la sala
        if (nombre == null || jugadores.stream().noneMatch(j -> j.getNombre().equalsIgnoreCase(nombre.trim()))) {
            throw new SalaException(Motivo.NO_REGISTRADO,
                    "No estas registrado en la sala. Registrate antes de confirmar.");
        }
        listos.add(clave(nombre));
        // Al menos 2 jugadores y todos listos: inicia sola, tambien con la sala llena.
        if (jugadores.size() >= MIN_JUGADORES && jugadores.stream().allMatch(this::estaListo)) {
            List<JugadorDTO> horario = new ArrayList<>(jugadores);
            horario.sort(Comparator.comparingInt(j -> ORDEN_HORARIO.indexOf(j.getColor())));
            int inicial = azar.nextInt(horario.size());
            List<JugadorDTO> orden = new ArrayList<>(horario.subList(inicial, horario.size()));
            orden.addAll(horario.subList(0, inicial));
            inicio = new InicioPartidaDTO(orden);
        }
    }

    @Override
    public List<JugadorDTO> obtenerJugadoresListos() {
        return jugadores.stream().filter(this::estaListo).toList();
    }

    @Override
    public InicioPartidaDTO obtenerInicioPartida() {
        return inicio;
    }

    private boolean estaListo(JugadorDTO jugador) {
        return listos.contains(clave(jugador.getNombre()));
    }

    private static String clave(String nombre) {
        return nombre.trim().toLowerCase(Locale.ROOT);
    }
}
