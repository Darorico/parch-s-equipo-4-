package mx.itson.parchis.partida;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mx.itson.parchis.dtos.ColorFicha;

/**
 * Reglas de una partida: turnos, tiradas y movimientos.
 *
 * CU-04 Abandonar partida: el jugador que abandona (o se desconecta) sale de la partida.
 * Sus fichas se quitan del tablero y su turno se salta desde ese momento. Si solo queda
 * un jugador, ese jugador gana.
 */
final class Partida {

    static final int MAXIMO_SEISES_SEGUIDOS = 3;
    static final int VALOR_PARA_REPETIR = 6;

    private final List<ColorFicha> ordenTurnos;
    private final Tablero tablero;
    private int turno;
    private Integer valorDado;
    private int seisesSeguidos;
    private ColorFicha ganador;
    /** CU-04: jugadores que abandonaron la partida. */
    private final Set<ColorFicha> abandonaron = EnumSet.noneOf(ColorFicha.class);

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

    Integer getValorDado() {
        return valorDado;
    }

    boolean esperandoTirada() {
        return valorDado == null && !terminada();
    }

    ColorFicha getGanador() {
        return ganador;
    }

    boolean terminada() {
        return ganador != null;
    }

    /** El jugador esta en la partida y no la ha abandonado. */
    boolean sigueJugando(ColorFicha color) {
        return ordenTurnos.contains(color) && !abandonaron.contains(color);
    }

    /** CU-04: jugadores que abandonaron, en el orden de los turnos. */
    List<ColorFicha> getAbandonaron() {
        return ordenTurnos.stream().filter(abandonaron::contains).toList();
    }

    /**
     * CU-04 Abandonar partida: quita al jugador de la partida.
     * Sus fichas salen del tablero y ya no le toca turno. Si era su turno, el turno pasa al
     * siguiente (aunque hubiera sacado 6). Si solo queda un jugador, ese jugador gana.
     *
     * @return true si el jugador salio en esta llamada; false si ya no estaba o la partida ya termino
     */
    boolean abandonar(ColorFicha jugador) {
        if (terminada() || !sigueJugando(jugador)) {
            return false;
        }
        boolean eraSuTurno = jugador == getJugadorEnTurno();
        abandonaron.add(jugador);
        tablero.quitarFichas(jugador);
        List<ColorFicha> quedan = ordenTurnos.stream().filter(this::sigueJugando).toList();
        if (quedan.size() == 1) {
            valorDado = null;
            ganador = quedan.get(0);
            turno = ordenTurnos.indexOf(ganador);
        } else if (eraSuTurno) {
            valorDado = null;
            pasarTurno();
        }
        return true;
    }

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

    List<Ficha> fichasQueSePuedenMover() {
        if (valorDado == null) {
            return List.of();
        }
        return tablero.fichasQueSePuedenMover(getJugadorEnTurno(), valorDado);
    }

    Movimiento moverFicha(ColorFicha jugador, int numeroFicha) {
        validarTurno(jugador);
        if (valorDado == null) {
            throw new IllegalStateException("Primero hay que lanzar el dado");
        }
        Movimiento movimiento = tablero.mover(tablero.ficha(jugador, numeroFicha), valorDado);
        int valor = valorDado;
        valorDado = null;
        if (tablero.fichasEnMeta(jugador) == Tablero.FICHAS_POR_JUGADOR) {
            ganador = jugador;
        } else {
            terminarTirada(valor);
        }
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

    private void terminarTirada(int valor) {
        boolean repite = valor == VALOR_PARA_REPETIR && seisesSeguidos < MAXIMO_SEISES_SEGUIDOS;
        if (!repite) {
            pasarTurno();
        }
    }

    /** El turno pasa al siguiente jugador que no haya abandonado. */
    private void pasarTurno() {
        seisesSeguidos = 0;
        do {
            turno = (turno + 1) % ordenTurnos.size();
        } while (abandonaron.contains(ordenTurnos.get(turno)));
    }
}
