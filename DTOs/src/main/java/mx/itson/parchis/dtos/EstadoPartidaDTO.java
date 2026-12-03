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
        String mensaje) {

    public EstadoPartidaDTO {
        jugadores = List.copyOf(jugadores);
        fichasQuePuedoMover = List.copyOf(fichasQuePuedoMover);
        fichas = List.copyOf(fichas);
    }

    public boolean esMiTurno() {
        return ganador == null && turno == miColor;
    }

    public int fichasEnMeta(ColorFicha color) {
        return (int) fichas.stream().filter(f -> f.color() == color && f.enMeta()).count();
    }

    public JugadorDTO jugador(ColorFicha color) {
        return jugadores.stream().filter(j -> j.getColor() == color).findFirst().orElse(null);
    }
}
