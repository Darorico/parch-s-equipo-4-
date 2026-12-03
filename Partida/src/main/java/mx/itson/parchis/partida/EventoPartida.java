package mx.itson.parchis.partida;

import mx.itson.parchis.dtos.ColorFicha;

record EventoPartida(int numero, String tipo, ColorFicha color, int valor) {

    static final String DADO = "DADO";
    static final String MOVER = "MOVER";
    static final String PEDIR_EVENTOS = "PARTIDA;PEDIR";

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
                || !(DADO.equals(partes[2]) || MOVER.equals(partes[2]))) {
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
