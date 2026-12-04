package mx.itson.parchis.dtos;

import java.util.List;

public record EstadoPartidaDTO(
        List<JugadorDTO> jugadores,
        ColorFicha miColor,
        ColorFicha turno,
        int ultimoValor,
        boolean puedoTirar,
        List<Integer> fichasQuePuedoMover,
        List<FichaDTO> fichas,
        ColorFicha ganador,
        String mensaje,
        List<ColorFicha> abandonaron) {

    public EstadoPartidaDTO {
        jugadores = List.copyOf(jugadores);
        abandonaron = List.copyOf(abandonaron);
        fichasQuePuedoMover = List.copyOf(fichasQuePuedoMover);
        fichas = List.copyOf(fichas);
    }

    public boolean esMiTurno() {
        return ganador == null && turno == miColor;
    }

    public int fichasEnMeta(ColorFicha color) {
        return (int) fichas.stream().filter(f -> f.color() == color && f.enMeta()).count();
    }

    /** CU-04: el jugador de ese color abandono la partida. */
    public boolean abandono(ColorFicha color) {
        return abandonaron.contains(color);
    }

    /** CU-04: el jugador de esta computadora abandono la partida. */
    public boolean abandoneYo() {
        return abandono(miColor);
    }

    public JugadorDTO jugador(ColorFicha color) {
        return jugadores.stream().filter(j -> j.getColor() == color).findFirst().orElse(null);
    }
}
