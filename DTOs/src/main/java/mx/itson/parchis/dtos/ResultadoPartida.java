package mx.itson.parchis.dtos;

/**
 * CU-05: como le fue a un jugador en una partida que termino.
 */
public enum ResultadoPartida {
    /** Metio sus 4 fichas a la meta, o fue el unico que quedo en la partida. */
    GANO,
    /** Siguio en la partida hasta el final, pero gano otro jugador. */
    PERDIO,
    /** Salio de la partida antes de que terminara (CU-04). */
    ABANDONO
}
