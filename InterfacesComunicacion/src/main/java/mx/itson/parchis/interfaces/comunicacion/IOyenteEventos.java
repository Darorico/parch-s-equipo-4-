package mx.itson.parchis.interfaces.comunicacion;

/** Quien quiera recibir eventos de otros peers implementa esta interfaz (Observer). */
public interface IOyenteEventos {

    /** Llego un evento de otro peer. */
    void eventoRecibido(Evento evento);
}
