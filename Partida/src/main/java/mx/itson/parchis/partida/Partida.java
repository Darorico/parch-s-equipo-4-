package mx.itson.parchis.partida;

import java.util.HashSet;
import java.util.List;
import mx.itson.parchis.dtos.ColorFicha;

final class Partida {

    static final int MAXIMO_SEISES_SEGUIDOS = 3;
    static final int VALOR_PARA_REPETIR = 6;

    private final List<ColorFicha> ordenTurnos;
    private final Tablero tablero;
    private int turno;
    private Integer valorDado;
    private int seisesSeguidos;
    private ColorFicha ganador;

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
            turno = (turno + 1) % ordenTurnos.size();
            seisesSeguidos = 0;
        }
    }
}
