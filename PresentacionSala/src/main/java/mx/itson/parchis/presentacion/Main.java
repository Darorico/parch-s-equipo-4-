package mx.itson.parchis.presentacion;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.fabricas.FabricaPantallas;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;

/**
 * Arranque de la aplicación. En cada computadora corre una sola copia, con un jugador.
 *
 * Opciones de red (VM Options en NetBeans, o -D al ejecutar el .jar):
 * <pre>
 *   PC 1: -Dparchis.puerto=5000
 *   PC 2: -Dparchis.puerto=5000 -Dparchis.peers=IP_DE_LA_PC_1:5000
 *   Sin MySQL (solo para probar la pantalla, sin red): -Dparchis.sala=mock
 * </pre>
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Se queda con el aspecto por omisión de Swing
        }
        SwingUtilities.invokeLater(Main::iniciar);
    }

    private static void iniciar() {
        ControlSala control;
        try {
            // Una sola instancia de ControlSala para toda la aplicación
            control = new ControlSala();
        } catch (RuntimeException e) {
            // Puerto ocupado, falta config.properties, etc. Con el .jar no hay consola: se avisa en ventana.
            JOptionPane.showMessageDialog(null,
                    "No se pudo iniciar la sala:\n" + e.getMessage(),
                    "Parchís en red", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        new Navegador(control, new FabricaPantallas()).ir(Destino.REGISTRO);
    }
}
