package mx.itson.parchis.presentacion.navegacion;

import java.awt.EventQueue;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.fabricas.FabricaPantallas;

/**
 * Lleva al usuario de una pantalla a otra. Solo hay una ventana visible a la vez:
 * al navegar se crea la pantalla destino (con FabricaPantallas), se muestra en el mismo
 * lugar de la pantalla anterior y la anterior se cierra.
 *
 * Las pantallas no se conocen entre sí: solo piden {@code navegador.ir(Destino.X)}.
 */
public final class Navegador {

    private final ControlSala control;
    private final FabricaPantallas fabrica;
    /** Ventana que se ve ahora; null antes de la primera pantalla. */
    private JFrame actual;

    public Navegador(ControlSala control, FabricaPantallas fabrica) {
        this.control = control;
        this.fabrica = fabrica;
    }

    /** Va a la pantalla indicada. */
    public void ir(Destino destino) {
        ir(destino, null);
    }

    /**
     * Va a la pantalla indicada y le pasa un aviso para que lo muestre al abrir
     * (por ejemplo, el motivo por el que se regresó al registro).
     *
     * @param aviso texto para el usuario, o null si no hay nada que avisar
     */
    public void ir(Destino destino, String aviso) {
        if (EventQueue.isDispatchThread()) {
            mostrar(destino, aviso);
        } else {
            SwingUtilities.invokeLater(() -> mostrar(destino, aviso));
        }
    }

    private void mostrar(Destino destino, String aviso) {
        JFrame anterior = actual;
        JFrame nueva = fabrica.crear(destino, control, this, aviso);
        if (anterior != null) {
            nueva.setLocation(anterior.getLocation());
        } else {
            nueva.setLocationRelativeTo(null);
        }
        actual = nueva;
        // Primero se muestra la nueva y luego se cierra la anterior: así nunca se queda sin ventanas.
        nueva.setVisible(true);
        if (anterior != null) {
            anterior.dispose();
        }
    }
}
