package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

/**
 * Evento numerado de la partida. Todos los peers aplican los eventos en el orden de su numero.
 * Solo el jugador en turno crea eventos numerados, asi nunca hay dos con el mismo numero.
 * CU-04: ABANDONO quita a un jugador (color) de la partida; lo crea quien lleva el turno.
 */
record EventoPartida(int numero, String tipo, ColorFicha color, int valor) {

    static final String DADO = "DADO";
    static final String MOVER = "MOVER";
    static final String ABANDONO = "ABANDONO";

    private static final String PREFIJO = "PARTIDA";
    private static final String SEPARADOR = ";";

    String aTexto() {
        return String.join(SEPARADOR, PREFIJO, String.valueOf(numero), tipo, color.name(), String.valueOf(valor));
    }

    static EventoPartida deTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String[] partes = texto.split(SEPARADOR);
        if (partes.length != 5 || !PREFIJO.equals(partes[0])
                || !(DADO.equals(partes[2]) || MOVER.equals(partes[2]) || ABANDONO.equals(partes[2]))) {
            return null;
        }
        try {
            return new EventoPartida(Integer.parseInt(partes[1]), partes[2],
                    ColorFicha.valueOf(partes[3]), Integer.parseInt(partes[4]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
