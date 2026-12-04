package mx.itson.parchis.presentacion.navegacion;

/**
 * Pantallas a las que se puede ir con el {@link Navegador}.
 * Si se agrega una pantalla nueva, se agrega aquí y en FabricaPantallas.
 */
public enum Destino {
    /** Pantalla 01: el jugador escribe su nombre y elige color y avatar (CU-01). */
    REGISTRO,
    /** Pantalla 02: el jugador ya está registrado y espera a los demás. */
    SALA_ESPERA,
    TABLERO,
    /** Pantalla 05: quien gano y las estadisticas de cada jugador (CU-05). */
    FIN_PARTIDA
}
