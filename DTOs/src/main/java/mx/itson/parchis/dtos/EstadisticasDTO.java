package mx.itson.parchis.dtos;

/**
 * CU-05: estadisticas de un jugador, sumando todas las partidas que ha jugado con ese nombre.
 * Se guardan en MySQL en la computadora del jugador y viajan a las demas por la red.
 *
 * @param nombre nombre del jugador (el mismo de su perfil)
 * @param jugadas partidas que jugo, incluidas las que abandono
 * @param ganadas partidas que gano
 * @param abandonadas partidas que abandono
 */
public record EstadisticasDTO(String nombre, int jugadas, int ganadas, int abandonadas) {

    /** Estadisticas de un jugador que todavia no ha terminado ninguna partida. */
    public static EstadisticasDTO sinPartidas(String nombre) {
        return new EstadisticasDTO(nombre, 0, 0, 0);
    }

    /** Partidas que jugo hasta el final y no gano. */
    public int perdidas() {
        return jugadas - ganadas - abandonadas;
    }
}
