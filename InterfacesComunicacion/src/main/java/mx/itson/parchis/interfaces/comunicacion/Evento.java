package mx.itson.parchis.interfaces.comunicacion;

/**
 * Evento que viaja entre peers.
 *
 * @param tipo tipo del evento, por ejemplo PARTIDA o SALA_REGISTRO
 * @param datos contenido del evento; cada subsistema decide su formato
 * @param origen id del peer que lo publico
 */
public record Evento(String tipo, String datos, String origen) {
}
