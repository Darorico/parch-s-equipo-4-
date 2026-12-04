package mx.itson.parchis.presentacion.fabricas;

import javax.swing.JFrame;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;
import mx.itson.parchis.presentacion.pantallas.PantallaFinPartida;
import mx.itson.parchis.presentacion.pantallas.PantallaRegistro;
import mx.itson.parchis.presentacion.pantallas.PantallaSalaEspera;
import mx.itson.parchis.presentacion.pantallas.PantallaTablero;
public final class FabricaPantallas {

    /**
     * @param destino pantalla que se quiere
     * @param control controlador único de la aplicación
     * @param navegador para que la pantalla pueda ir a otra
     * @param aviso texto que la pantalla muestra al abrir, o null
     */
    public JFrame crear(Destino destino, ControlSala control, Navegador navegador, String aviso) {
        return switch (destino) {
            case REGISTRO -> new PantallaRegistro(control, navegador, aviso);
            case SALA_ESPERA -> new PantallaSalaEspera(control, navegador);
            case TABLERO -> new PantallaTablero(control.obtenerControlPartida(), navegador);
            case FIN_PARTIDA -> new PantallaFinPartida(control.obtenerControlPartida());
        };
    }
}
