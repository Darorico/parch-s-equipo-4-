package mx.itson.parchis.presentacion.pantallas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.partida.PartidaException;
import mx.itson.parchis.presentacion.componentes.AvatarIcono;
import mx.itson.parchis.presentacion.componentes.DadoIcono;
import mx.itson.parchis.presentacion.componentes.TableroPanel;
import mx.itson.parchis.presentacion.control.ControlPartida;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;

public class PantallaTablero extends JFrame {

    private static final int REVISION_MS = 250;
    private static final int ANCHO_LATERAL = 270;
    private static final int TAMANO_AVATAR = 44;
    private static final int TAMANO_DADO = 64;
    /** CU-05: tiempo para ver la ultima jugada antes de pasar a la pantalla de fin de partida. */
    private static final int PAUSA_FIN_MS = 2500;

    private final ControlPartida control;
    private final Navegador navegador;
    private final TableroPanel tablero = new TableroPanel(this::alElegirFicha);
    private final JPanel panelJugadores = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel lblTurno = new JLabel(" ");
    private final JLabel lblDado = new JLabel(new DadoIcono(0, TAMANO_DADO));
    private final JButton btnLanzar = new JButton("Lanzar dado");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JLabel lblAyuda = new JLabel(" ");
    private final JLabel lblError = new JLabel(" ");
    private final JButton btnAbandonar = new JButton("Abandonar partida");
    private final Timer revision = new Timer(REVISION_MS, e -> refrescar());

    private EstadoPartidaDTO mostrado;
    private boolean ganadorAvisado;
    private boolean saliendo;

    public PantallaTablero(ControlPartida control, Navegador navegador) {
        this.control = control;
        this.navegador = navegador;
        construirPantalla();
        refrescar();
        pack();
        setMinimumSize(getSize());
        revision.start();
    }

    private void construirPantalla() {
        setTitle("Parchis en red - Partida");
        // CU-04: cerrar la ventana es abandonar la partida (se pide confirmacion).
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                alAbandonar();
            }
        });

        JPanel raiz = new JPanel(new BorderLayout(16, 0));
        raiz.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tablero.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        raiz.add(tablero, BorderLayout.CENTER);

        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        agregar(lateral, (JComponent) Box.createRigidArea(new Dimension(ANCHO_LATERAL, 0)));

        JLabel titulo = new JLabel("Jugadores");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
        agregar(lateral, titulo);
        lateral.add(Box.createVerticalStrut(6));
        agregar(lateral, panelJugadores);
        lateral.add(Box.createVerticalStrut(16));

        lblTurno.setFont(lblTurno.getFont().deriveFont(Font.BOLD, 15f));
        agregar(lateral, lblTurno);
        lateral.add(Box.createVerticalStrut(8));

        JPanel filaDado = new JPanel(new BorderLayout(12, 0));
        filaDado.add(lblDado, BorderLayout.WEST);
        btnLanzar.setFont(btnLanzar.getFont().deriveFont(Font.BOLD, 15f));
        btnLanzar.addActionListener(e -> alLanzarDado());
        filaDado.add(btnLanzar, BorderLayout.CENTER);
        agregar(lateral, filaDado);
        lateral.add(Box.createVerticalStrut(12));

        agregar(lateral, lblMensaje);
        lateral.add(Box.createVerticalStrut(6));
        lblAyuda.setForeground(Color.DARK_GRAY);
        agregar(lateral, lblAyuda);
        lateral.add(Box.createVerticalStrut(6));
        lblError.setForeground(Color.RED);
        agregar(lateral, lblError);
        lateral.add(Box.createVerticalStrut(16));
        btnAbandonar.addActionListener(e -> alAbandonar());
        agregar(lateral, btnAbandonar);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.add(lateral, BorderLayout.NORTH);
        raiz.add(derecha, BorderLayout.EAST);
        getContentPane().add(raiz);
        getRootPane().setDefaultButton(btnLanzar);
    }

    private static void agregar(JPanel lateral, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(ANCHO_LATERAL, c.getMaximumSize().height));
        lateral.add(c);
    }

    private void refrescar() {
        EstadoPartidaDTO estado = control.obtenerEstado();
        if (estado.equals(mostrado)) {
            return;
        }
        mostrado = estado;
        tablero.setEstado(estado);
        mostrarJugadores(estado);

        JugadorDTO enTurno = estado.jugador(estado.turno());
        if (estado.ganador() != null) {
            lblTurno.setText("Ganó " + estado.jugador(estado.ganador()).getNombre());
            lblTurno.setForeground(PaletaFichas.de(estado.ganador()));
        } else {
            lblTurno.setText(estado.esMiTurno() ? "Es tu turno" : "Turno de " + enTurno.getNombre());
            lblTurno.setForeground(PaletaFichas.de(estado.turno()));
        }
        lblDado.setIcon(new DadoIcono(estado.ultimoValor(), TAMANO_DADO));
        btnLanzar.setEnabled(estado.puedoTirar());
        lblMensaje.setText(html(estado.mensaje()));
        lblAyuda.setText(html(textoAyuda(estado)));

        // CU-05: la partida termino; despues de ver la ultima jugada se pasa a la pantalla de fin.
        // Quien abandono no pasa: su aplicacion se cierra (CU-04).
        if (estado.ganador() != null && !ganadorAvisado && !estado.abandoneYo() && !saliendo) {
            ganadorAvisado = true;
            Timer aFin = new Timer(PAUSA_FIN_MS, e -> {
                if (!saliendo) {
                    navegador.ir(Destino.FIN_PARTIDA);
                }
            });
            aFin.setRepeats(false);
            aFin.start();
        }
    }

    private static String textoAyuda(EstadoPartidaDTO estado) {
        if (!estado.esMiTurno()) {
            return " ";
        }
        if (estado.puedoTirar()) {
            return "Presiona \"Lanzar dado\".";
        }
        return "Haz clic en una de tus fichas marcadas para moverla.";
    }

    private void mostrarJugadores(EstadoPartidaDTO estado) {
        panelJugadores.removeAll();
        for (JugadorDTO j : estado.jugadores()) {
            panelJugadores.add(filaJugador(j, estado));
        }
        panelJugadores.revalidate();
        panelJugadores.repaint();
    }

    private JPanel filaJugador(JugadorDTO j, EstadoPartidaDTO estado) {
        boolean abandono = estado.abandono(j.getColor());
        Color color = abandono ? Color.GRAY : PaletaFichas.de(j.getColor());
        boolean enTurno = !abandono && estado.ganador() == null && j.getColor() == estado.turno();
        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(enTurno ? color : Color.LIGHT_GRAY, enTurno ? 3 : 1),
                BorderFactory.createEmptyBorder(4, 6, 4, 8)));
        fila.add(new JLabel(new AvatarIcono(j.getAvatar(), color, TAMANO_AVATAR)), BorderLayout.WEST);

        boolean soyYo = j.getColor() == estado.miColor();
        JLabel nombre = new JLabel("<html><b>" + escapar(j.getNombre()) + (soyYo ? " (tú)" : "") + "</b><br>"
                + PaletaFichas.nombre(j.getColor()) + (enTurno ? " - turno" : "")
                + (abandono ? " - abandono" : "") + "</html>");
        if (abandono) {
            nombre.setForeground(Color.GRAY);
        }
        fila.add(nombre, BorderLayout.CENTER);

        JLabel meta = new JLabel(abandono ? "<html><center>Fuera de<br>la partida</center></html>"
                : "<html><center>En meta<br><b>" + estado.fichasEnMeta(j.getColor())
                + " / 4</b></center></html>", SwingConstants.CENTER);
        fila.add(meta, BorderLayout.EAST);
        return fila;
    }

    private void alLanzarDado() {
        try {
            control.lanzarDado();
            lblError.setText(" ");
        } catch (PartidaException ex) {
            lblError.setText(html(ex.getMessage()));
        }
        refrescar();
    }

    private void alElegirFicha(int numero) {
        try {
            control.moverFicha(numero);
            lblError.setText(" ");
        } catch (PartidaException ex) {
            lblError.setText(html(ex.getMessage()));
        }
        refrescar();
    }

    /**
     * CU-04 Abandonar partida. Pide confirmacion, avisa a las demas computadoras (sus fichas salen
     * del tablero y se salta su turno) y cierra la aplicacion. Si la partida ya termino, solo cierra.
     */
    private void alAbandonar() {
        if (saliendo) {
            return;
        }
        EstadoPartidaDTO estado = control.obtenerEstado();
        if (estado.ganador() == null && !estado.abandoneYo()) {
            int respuesta = JOptionPane.showConfirmDialog(this,
                    "Si abandonas, tus fichas salen del tablero y ya no puedes regresar a esta partida.\n"
                    + "Quieres abandonar la partida?",
                    "Parchis en red - Abandonar partida", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (respuesta != JOptionPane.YES_OPTION) {
                return;
            }
            control.abandonarPartida();
            saliendo = true;
            revision.stop();
            refrescar();
            JOptionPane.showMessageDialog(this,
                    "Abandonaste la partida. Las demas computadoras ya fueron avisadas.",
                    "Parchis en red - Abandonar partida", JOptionPane.INFORMATION_MESSAGE);
        }
        saliendo = true;
        dispose();
        System.exit(0);
    }

    private static String html(String texto) {
        return "<html><div style='width:" + (ANCHO_LATERAL - 20) + "px'>" + escapar(texto) + "</div></html>";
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
