package mx.itson.parchis.presentacion.componentes;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import mx.itson.parchis.presentacion.recursos.Avatares;

public class SelectorAvatar extends JPanel {

    private static final int TAMANO = 64;

    private final JLabel[] etiquetas = new JLabel[Avatares.TOTAL];
    private int seleccionado = 0;
    private Color aro = Color.GRAY;

    public SelectorAvatar() {
        super(new FlowLayout(FlowLayout.CENTER, 6, 4));
        setOpaque(false);
        for (int i = 0; i < etiquetas.length; i++) {
            final int numero = i;
            JLabel etiqueta = new JLabel();
            etiqueta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            etiqueta.setToolTipText("Avatar " + (i + 1));
            etiqueta.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setSeleccionado(numero);
                }
            });
            etiquetas[i] = etiqueta;
            add(etiqueta);
        }
        redibujar();
    }

    public int getSeleccionado() {
        return seleccionado;
    }

    public void setSeleccionado(int avatar) {
        if (avatar >= 0 && avatar < etiquetas.length) {
            seleccionado = avatar;
            redibujar();
        }
    }

    public void setAro(Color aro) {
        this.aro = aro;
        redibujar();
    }

    private void redibujar() {
        for (int i = 0; i < etiquetas.length; i++) {
            boolean elegido = i == seleccionado;
            etiquetas[i].setIcon(new AvatarIcono(i, elegido ? aro : new Color(0xB0BEC5), TAMANO, elegido));
        }
        repaint();
    }
}
