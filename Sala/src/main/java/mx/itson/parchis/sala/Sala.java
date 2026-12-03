package mx.itson.parchis.sala;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.interfaces.IFachadaSala;

/**
 * Entidad interna del subsistema Sala: los jugadores que están en la sala de espera,
 * en orden de registro. Responde las preguntas del CU-01 (nombre disponible,
 * color disponible, sala llena); quién lanza las excepciones es FachadaSala.
 *
 * <h2>Regla del P2P: gana el registro más antiguo</h2>
 * Como no hay servidor, dos peers pueden registrar el mismo nombre o color casi al mismo
 * tiempo. Por eso la sala guarda todas las solicitudes de registro que conoce (propias y
 * de otros peers) y calcula quién queda dentro siempre de la misma forma:
 * <ol>
 *   <li>Ordena las solicitudes de la más antigua a la más nueva; si empatan en la hora,
 *       por nombre en orden alfabético (y, si también empatan, por el peer de origen).</li>
 *   <li>Las recorre en ese orden y deja entrar a cada una si su nombre y su color están
 *       libres y la sala no está llena.</li>
 * </ol>
 * Como todos los peers terminan conociendo las mismas solicitudes y aplican la misma regla,
 * todos llegan a la misma sala sin necesitar un servidor que decida, sin importar
 * en qué orden les llegaron los mensajes.
 *
 * <h2>CU-02 Iniciar partida</h2>
 * La sala tambien guarda las confirmaciones "Listo". Cuando hay al menos 2 jugadores y todos
 * confirmaron, la partida inicia: ReglaInicioPartida elige quien empieza y ordena los turnos
 * en sentido horario. Desde ese momento la sala se cierra y ya no cambia.
 */
final class Sala {

    /** Orden de la regla: más antiguo primero; empate por nombre y luego por peer de origen. */
    static final Comparator<Jugador> ORDEN = Comparator
            .comparing(Jugador::getFechaRegistro)
            .thenComparing(j -> j.getNombre().toLowerCase(Locale.ROOT))
            .thenComparing(Jugador::getOrigen);

    /** Todas las solicitudes de registro conocidas, aunque hayan perdido contra otra. */
    private final List<Jugador> solicitudes = new ArrayList<>();
    /** Los que quedaron dentro según la regla, en orden de registro. */
    private List<Jugador> jugadores = List.of();
    /** CU-02: numero al azar de cada jugador que confirmo "Listo" (llave: nombre en minusculas). */
    private final Map<String, Integer> listos = new HashMap<>();
    /** CU-02: orden de turnos; null mientras la partida no inicia. Al iniciar, la sala se cierra. */
    private List<Jugador> ordenTurnos;
    /** CU-02: aviso de inicio de otro peer que espera el registro de alguno de sus jugadores. */
    private List<String> inicioPendiente;

    /** A2: nadie más usa ese nombre (sin distinguir mayúsculas). */
    boolean nombreDisponible(String nombre) {
        return jugadores.stream().noneMatch(j -> j.getNombre().equalsIgnoreCase(nombre));
    }

    /** A3: nadie más usa ese color. */
    boolean colorDisponible(ColorFicha color) {
        return jugadores.stream().noneMatch(j -> j.getColor() == color);
    }

    /** A3: ya hay MAX_JUGADORES en la sala. */
    boolean estaLlena() {
        return jugadores.size() >= IFachadaSala.MAX_JUGADORES;
    }

    /**
     * Agrega una solicitud de registro (de este peer o de otro) y vuelve a aplicar la regla.
     * Si la partida ya inicio, la sala esta cerrada y la solicitud no se toma en cuenta.
     *
     * @return true si el jugador quedó dentro de la sala
     */
    boolean agregarJugador(Jugador jugador) {
        if (partidaIniciada()) {
            return false;
        }
        solicitudes.add(jugador);
        recalcular();
        if (!intentarAdoptarInicio()) {
            // Si alguien perdio su lugar y los que quedan ya estaban listos, la partida inicia.
            iniciarSiCorresponde();
        }
        return jugadores.contains(jugador);
    }

    // ---------- CU-02 Iniciar partida ----------

    /**
     * Guarda la confirmacion "Listo" de un jugador (de este peer o de otro) y, si ya se
     * cumplen las condiciones, inicia la partida.
     *
     * Si llegan dos confirmaciones del mismo nombre se queda la de numero menor, asi todos
     * los peers se quedan con la misma sin importar en que orden les llegaron.
     * La confirmacion se guarda aunque el jugador todavia no este en la sala: puede que su
     * registro aun no llegue a este peer.
     *
     * @return true si con esta confirmacion inicio la partida
     */
    boolean confirmarListo(String nombre, int azar) {
        if (partidaIniciada()) {
            return false;
        }
        listos.merge(clave(nombre), azar, Math::min);
        return iniciarSiCorresponde();
    }

    /** Copia de las confirmaciones conocidas (nombre en minusculas y su numero al azar). */
    Map<String, Integer> getListos() {
        return Map.copyOf(listos);
    }

    /** El jugador ya confirmo que esta listo. */
    boolean estaListo(String nombre) {
        return listos.containsKey(clave(nombre));
    }

    /** Jugadores de la sala que ya confirmaron, en orden de registro. */
    List<Jugador> getJugadoresListos() {
        return jugadores.stream().filter(j -> estaListo(j.getNombre())).toList();
    }

    /**
     * Condicion del CU-02: al menos MIN_JUGADORES registrados y todos listos.
     * Con la sala llena (4 jugadores) es la misma condicion: en cuanto el ultimo confirma,
     * la partida arranca sola, sin que nadie tenga que presionar otro boton.
     */
    boolean puedeIniciar() {
        return !partidaIniciada()
                && jugadores.size() >= IFachadaSala.MIN_JUGADORES
                && jugadores.stream().allMatch(j -> estaListo(j.getNombre()));
    }

    /**
     * Inicia la partida si se cumplen las condiciones: elige al azar quien empieza con los
     * numeros de las confirmaciones y ordena los turnos en sentido horario.
     *
     * @return true si la partida inicio en esta llamada
     */
    boolean iniciarSiCorresponde() {
        if (!puedeIniciar()) {
            return false;
        }
        long semilla = 0;
        for (Jugador j : jugadores) {
            semilla += listos.get(clave(j.getNombre()));
        }
        ordenTurnos = ReglaInicioPartida.ordenDeTurnos(jugadores, semilla);
        return true;
    }

    /**
     * Aplica el aviso de inicio que mando otro peer. Si este peer todavia no inicia la partida,
     * se queda con el orden del aviso; los jugadores de la sala quedan solo los de ese orden.
     * Si aun no conoce a alguno de esos jugadores, el aviso se guarda y se aplica cuando llegue
     * su registro.
     *
     * @return true si con este aviso inicio la partida en este peer
     */
    boolean adoptarInicio(List<String> ordenNombres) {
        if (partidaIniciada()) {
            return false;
        }
        inicioPendiente = List.copyOf(ordenNombres);
        return intentarAdoptarInicio();
    }

    boolean partidaIniciada() {
        return ordenTurnos != null;
    }

    /** Orden de turnos de la partida; null si todavia no inicia. */
    List<Jugador> getOrdenTurnos() {
        return ordenTurnos;
    }

    private boolean intentarAdoptarInicio() {
        if (inicioPendiente == null || partidaIniciada()) {
            return false;
        }
        List<Jugador> orden = new ArrayList<>();
        for (String nombre : inicioPendiente) {
            Jugador encontrado = solicitudes.stream()
                    .filter(j -> j.getNombre().equalsIgnoreCase(nombre))
                    .sorted(ORDEN)
                    .findFirst()
                    .orElse(null);
            if (encontrado == null) {
                return false;
            }
            orden.add(encontrado);
        }
        ordenTurnos = List.copyOf(orden);
        // En la sala se quedan exactamente los jugadores de la partida, en orden de registro.
        jugadores = orden.stream().sorted(ORDEN).toList();
        inicioPendiente = null;
        return true;
    }

    private static String clave(String nombre) {
        return nombre.trim().toLowerCase(Locale.ROOT);
    }

    /** Copia de solo lectura, en orden de registro. */
    List<Jugador> getJugadores() {
        return jugadores;
    }

    /** Todas las solicitudes conocidas, incluidas las que perdieron (para compartirlas en la red). */
    List<Jugador> getSolicitudes() {
        return List.copyOf(solicitudes);
    }

    /** Aplica la regla "gana el registro más antiguo" a todas las solicitudes. */
    private void recalcular() {
        List<Jugador> dentro = new ArrayList<>();
        for (Jugador candidato : solicitudes.stream().sorted(ORDEN).toList()) {
            boolean choca = dentro.stream().anyMatch(j ->
                    j.getNombre().equalsIgnoreCase(candidato.getNombre())
                    || j.getColor() == candidato.getColor());
            if (!choca && dentro.size() < IFachadaSala.MAX_JUGADORES) {
                dentro.add(candidato);
            }
        }
        jugadores = List.copyOf(dentro);
    }
}
