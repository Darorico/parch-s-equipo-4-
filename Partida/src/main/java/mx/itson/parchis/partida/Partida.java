package mx.itson.parchis.partida;

import java.util.HashSet;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * Una partida en juego: de quién es el turno, qué salió en el dado y quién ganó.
 * Las reglas de movimiento las aplica {@link Tablero}.
 *
 * <h2>Cómo va un turno</h2>
 * <ol>
 *   <li>El jugador en turno lanza el dado ({@link #lanzarDado}, CU-04).</li>
 *   <li>Si ninguna de sus fichas se puede mover, el turno pasa solo.</li>
 *   <li>Si puede, elige qué ficha mover ({@link #moverFicha}, CU-06).</li>
 *   <li>Si sacó 6, vuelve a tirar; pero en un turno se tira por 6 máximo tres veces seguidas:
 *       después del tercer 6 el turno pasa al siguiente.</li>
 * </ol>
 * Los turnos siguen el orden que llega del CU-02 (sentido horario) y no cambian en toda la
 * partida. La partida termina cuando un jugador tiene sus cuatro fichas en la meta.
 *
 * <h2>P2P</h2>
 * Todos los peers tienen su propia Partida y aplican las mismas tiradas y movimientos en el
 * mismo orden, así que todos llegan al mismo tablero sin necesitar un servidor.
 */
final class Partida {

    /** Veces seguidas que se puede volver a tirar por sacar 6 en un mismo turno. */
    static final int MAXIMO_SEISES_SEGUIDOS = 3;
    static final int VALOR_PARA_REPETIR = 6;

    private final List<ColorFicha> ordenTurnos;
    private final Tablero tablero;
    private int turno;
    /** Valor del dado que falta usar; null mientras el jugador en turno tiene que tirar. */
    private Integer valorDado;
    private int seisesSeguidos;
    private ColorFicha ganador;

    /**
     * @param ordenTurnos colores de los jugadores en el orden de sus turnos; el primero empieza
     */
    Partida(List<ColorFicha> ordenTurnos) {
        if (ordenTurnos.size() < 2 || ordenTurnos.size() > 4) {
            throw new IllegalArgumentException("Una partida es de 2 a 4 jugadores");
        }
        if (new HashSet<>(ordenTurnos).size() != ordenTurnos.size()) {
            throw new IllegalArgumentException("Cada jugador debe tener un color distinto");
        }
        this.ordenTurnos = List.copyOf(ordenTurnos);
        this.tablero = new Tablero(this.ordenTurnos);
    }

    ColorFicha getJugadorEnTurno() {
        return ordenTurnos.get(turno);
    }

    List<ColorFicha> getOrdenTurnos() {
        return ordenTurnos;
    }

    Tablero getTablero() {
        return tablero;
    }

    /** Valor del dado que el jugador en turno tiene que usar, o null si le toca tirar. */
    Integer getValorDado() {
        return valorDado;
    }

    boolean esperandoTirada() {
        return valorDado == null && !terminada();
    }

    /** Color del ganador, o null mientras nadie gana. */
    ColorFicha getGanador() {
        return ganador;
    }

    boolean terminada() {
        return ganador != null;
    }

    /**
     * CU-04: el jugador en turno lanzó el dado y salió ese valor.
     *
     * @return las fichas que puede mover; si no hay ninguna, el turno ya pasó
     *         (o, si sacó 6, ya le toca volver a tirar)
     */
    List<Ficha> lanzarDado(ColorFicha jugador, int valor) {
        validarTurno(jugador);
        if (valorDado != null) {
            throw new IllegalStateException("Primero hay que mover una ficha");
        }
        if (valor < 1 || valor > Dado.CARAS) {
            throw new IllegalArgumentException("El dado solo da de 1 a 6");
        }
        if (valor == VALOR_PARA_REPETIR) {
            seisesSeguidos++;
        }
        List<Ficha> movibles = tablero.fichasQueSePuedenMover(jugador, valor);
        if (movibles.isEmpty()) {
            terminarTirada(valor);
        } else {
            valorDado = valor;
        }
        return movibles;
    }

    /** Fichas que el jugador en turno puede mover con el valor que sacó. */
    List<Ficha> fichasQueSePuedenMover() {
        if (valorDado == null) {
            return List.of();
        }
        return tablero.fichasQueSePuedenMover(getJugadorEnTurno(), valorDado);
    }

    /**
     * CU-06: el jugador en turno mueve una de sus fichas con el valor que sacó.
     *
     * @param numeroFicha número de la ficha (1 a 4)
     * @return lo que pasó: si salió de su casa, si capturó o si llegó a la meta
     */
    Movimiento moverFicha(ColorFicha jugador, int numeroFicha) {
        validarTurno(jugador);
        if (valorDado == null) {
            throw new IllegalStateException("Primero hay que lanzar el dado");
        }
        Movimiento movimiento = tablero.mover(tablero.ficha(jugador, numeroFicha), valorDado);
        if (tablero.fichasEnMeta(jugador) == Tablero.FICHAS_POR_JUGADOR) {
            ganador = jugador;
            valorDado = null;
            return movimiento;
        }
        int valor = valorDado;
        valorDado = null;
        terminarTirada(valor);
        return movimiento;
    }

    private void validarTurno(ColorFicha jugador) {
        if (terminada()) {
            throw new IllegalStateException("La partida ya terminó");
        }
        if (jugador != getJugadorEnTurno()) {
            throw new IllegalStateException("No es el turno de " + jugador);
        }
    }

    /** Con 6 vuelve a tirar (hasta tres seguidos); con otro valor pasa el turno. */
    private void terminarTirada(int valor) {
        boolean repite = valor == VALOR_PARA_REPETIR && seisesSeguidos < MAXIMO_SEISES_SEGUIDOS;
        if (!repite) {
            turno = (turno + 1) % ordenTurnos.size();
            seisesSeguidos = 0;
        }
    }
}
