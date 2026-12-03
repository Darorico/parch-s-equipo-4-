package mx.itson.parchis.presentacion.pantallas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.presentacion.componentes.AvatarIcono;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;


public class PantallaSalaEspera extends JFrame {

    private static final int REVISION_MS = 500;
    private static final int TAMANO_AVATAR = 96;

    private final ControlSala control;
    private final Navegador navegador;

    private final JLabel lblSaludo = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblContador = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblEstado = new JLabel("", SwingConstants.CENTER);
    private final JPanel panelLugares = new JPanel(new GridLayout(1, IFachadaSala.MAX_JUGADORES, 12, 0));

    private List<JugadorDTO> mostrados = null;
    private final Timer revision = new Timer(REVISION_MS, e -> revisarSala());

    public PantallaSalaEspera(ControlSala control, Navegador navegador) {
        this.control = control;
        this.navegador = navegador;
        construirPantalla();
        refrescar();
        pack();
        setMinimumSize(getSize());
        revision.start();
    }

    private void construirPantalla() {
        setTitle("Parchis en red - Sala de espera");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel arriba = new JPanel(new GridLayout(2, 1, 0, 4));
        JLabel titulo = new JLabel("Sala de espera", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        arriba.add(titulo);
        arriba.add(lblSaludo);
        raiz.add(arriba, BorderLayout.NORTH);

        panelLugares.setPreferredSize(new java.awt.Dimension(
                IFachadaSala.MAX_JUGADORES * (TAMANO_AVATAR + 12) + 16, TAMANO_AVATAR + 80));
        panelLugares.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        raiz.add(panelLugares, BorderLayout.CENTER);

        JPanel abajo = new JPanel(new GridLayout(2, 1, 0, 4));
        lblContador.setFont(lblContador.getFont().deriveFont(Font.BOLD));
        abajo.add(lblContador);
        abajo.add(lblEstado);
        raiz.add(abajo, BorderLayout.SOUTH);

        getContentPane().add(raiz);
    }

    private void revisarSala() {
        List<SalaException> avisos = control.registrosPerdidos();
        if (!avisos.isEmpty() || !control.tieneJugadorLocal()) {

            revision.stop();
            String aviso = avisos.isEmpty() ? null : avisos.get(0).getMessage();
            navegador.ir(Destino.REGISTRO, aviso);
            return;
        }
        if (!control.obtenerJugadores().equals(mostrados)) {
            refrescar();
        }
    }

    private void refrescar() {
        mostrados = control.obtenerJugadores();
        JugadorDTO yo = control.getJugadorLocal();
        lblSaludo.setText(yo == null ? " " : "Hola, " + yo.getNombre() + ". Ya estas registrado.");

        panelLugares.removeAll();
        for (int i = 0; i < IFachadaSala.MAX_JUGADORES; i++) {
            panelLugares.add(i < mostrados.size() ? lugarOcupado(mostrados.get(i), yo) : lugarVacio());
        }
        panelLugares.revalidate();
        panelLugares.repaint();

        lblContador.setText("Jugadores: " + mostrados.size() + " / " + IFachadaSala.MAX_JUGADORES);
        lblEstado.setText(mostrados.size() < IFachadaSala.MAX_JUGADORES
                ? "Esperando a mas jugadores..."
                : "La sala esta completa");
    }

    private JPanel lugarOcupado(JugadorDTO j, JugadorDTO yo) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        JLabel avatar = new JLabel(new AvatarIcono(j.getAvatar(), PaletaFichas.de(j.getColor()), TAMANO_AVATAR));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        boolean esMio = yo != null && yo.equals(j);
        JLabel nombre = new JLabel("<html><div style='text-align:center'>" + escapar(j.getNombre())
                + (esMio ? "<br><b>(tú)</b>" : "") + "</div></html>", SwingConstants.CENTER);
        nombre.setPreferredSize(new java.awt.Dimension(TAMANO_AVATAR, 40));
        JLabel color = new JLabel(PaletaFichas.nombre(j.getColor()), SwingConstants.CENTER);
        color.setForeground(PaletaFichas.de(j.getColor()));
        color.setFont(color.getFont().deriveFont(Font.BOLD));
        p.add(avatar, BorderLayout.NORTH);
        p.add(nombre, BorderLayout.CENTER);
        p.add(color, BorderLayout.SOUTH);
        return p;
    }

    private JPanel lugarVacio() {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        JLabel avatar = new JLabel(new AvatarIcono(-1, Color.GRAY, TAMANO_AVATAR));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel texto = new JLabel("Esperando...", SwingConstants.CENTER);
        texto.setForeground(Color.GRAY);
        texto.setPreferredSize(new java.awt.Dimension(TAMANO_AVATAR, 40));
        p.add(avatar, BorderLayout.NORTH);
        p.add(texto, BorderLayout.CENTER);
        return p;
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override
    public void dispose() {
        revision.stop();
        super.dispose();
    }
}
