package mx.itson.parchis.presentacion.pantallas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.EstadisticasDTO;
import mx.itson.parchis.dtos.EstadoPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.presentacion.componentes.AvatarIcono;
import mx.itson.parchis.presentacion.control.ControlPartida;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;

/**
 * Pantalla 05: fin de la partida (CU-05 Terminar partida y registrar estadisticas).
 *
 * Muestra quien gano y como (sus 4 fichas en la meta, o fue el unico que quedo), como le fue a
 * cada jugador en esta partida y sus estadisticas de todas sus partidas. Las estadisticas de cada
 * jugador las guarda su propia computadora y llegan por la red, por eso la pantalla se revisa cada
 * medio segundo hasta que llegan las de todos.
 */
public class PantallaFinPartida extends JFrame {

    private static final int REVISION_MS = 500;
    private static final int TAMANO_GANADOR = 120;
    private static final int TAMANO_AVATAR = 44;
    private static final int FICHAS_POR_JUGADOR = 4;
    private static final String SIN_DATOS = "--";
    private static final String[] COLUMNAS = {
        "", "Jugador", "Esta partida", "En meta", "Jugadas", "Ganadas", "Perdidas", "Abandonadas"};

    private final ControlPartida control;
    private final JPanel tabla = new JPanel(new GridBagLayout());
    private final JLabel lblNota = new JLabel(" ", SwingConstants.CENTER);
    private final Timer revision = new Timer(REVISION_MS, e -> refrescarEstadisticas());

    private final EstadoPartidaDTO estado;
    private List<EstadisticasDTO> mostradas;

    public PantallaFinPartida(ControlPartida control) {
        this.control = control;
        this.estado = control.obtenerEstado();
        construirPantalla();
        refrescarEstadisticas();
        pack();
        setMinimumSize(getSize());
        revision.start();
    }

    private void construirPantalla() {
        setTitle("Parchis en red - Fin de la partida");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });

        JPanel raiz = new JPanel(new BorderLayout(0, 16));
        raiz.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));
        raiz.add(construirGanador(), BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        JLabel titulo = new JLabel("Estadisticas de los jugadores");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
        centro.add(titulo, BorderLayout.NORTH);
        tabla.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        centro.add(tabla, BorderLayout.CENTER);
        lblNota.setForeground(Color.DARK_GRAY);
        centro.add(lblNota, BorderLayout.SOUTH);
        raiz.add(centro, BorderLayout.CENTER);

        JButton btnSalir = new JButton("Salir");
        btnSalir.setFont(btnSalir.getFont().deriveFont(Font.BOLD, 15f));
        btnSalir.addActionListener(e -> salir());
        JPanel abajo = new JPanel(new FlowLayout(FlowLayout.CENTER));
        abajo.add(btnSalir);
        raiz.add(abajo, BorderLayout.SOUTH);

        getContentPane().add(raiz);
        getRootPane().setDefaultButton(btnSalir);
    }

    /** Avatar grande del ganador, quien gano y por que. */
    private JPanel construirGanador() {
        ColorFicha colorGanador = estado.ganador();
        JugadorDTO ganador = colorGanador == null ? null : estado.jugador(colorGanador);
        Color color = PaletaFichas.de(colorGanador);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        JLabel avatar = new JLabel(new AvatarIcono(ganador == null ? -1 : ganador.getAvatar(), color,
                TAMANO_GANADOR), SwingConstants.CENTER);
        panel.add(avatar, BorderLayout.NORTH);

        JLabel titulo = new JLabel(textoGanador(ganador), SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        titulo.setForeground(color);
        panel.add(titulo, BorderLayout.CENTER);

        JLabel motivo = new JLabel(textoMotivo(), SwingConstants.CENTER);
        motivo.setFont(motivo.getFont().deriveFont(15f));
        panel.add(motivo, BorderLayout.SOUTH);
        return panel;
    }

    private String textoGanador(JugadorDTO ganador) {
        if (ganador == null) {
            return "La partida termino";
        }
        return ganador.getColor() == estado.miColor()
                ? "Ganaste la partida!"
                : "Gano " + ganador.getNombre();
    }

    private String textoMotivo() {
        if (estado.ganador() == null) {
            return " ";
        }
        if (estado.fichasEnMeta(estado.ganador()) == FICHAS_POR_JUGADOR) {
            return "Metio sus " + FICHAS_POR_JUGADOR + " fichas a la meta.";
        }
        return "Fue el unico jugador que quedo en la partida.";
    }

    /** Vuelve a dibujar la tabla solo si llegaron estadisticas nuevas. */
    private void refrescarEstadisticas() {
        List<EstadisticasDTO> actuales = new ArrayList<>();
        for (JugadorDTO j : estado.jugadores()) {
            actuales.add(control.obtenerEstadisticas(j.getColor()));
        }
        if (actuales.equals(mostradas)) {
            return;
        }
        mostradas = actuales;
        dibujarTabla();

        long faltan = actuales.stream().filter(e -> e == null).count();
        if (faltan == 0) {
            revision.stop();
            lblNota.setText("Cada computadora guardo las estadisticas de su jugador.");
        } else {
            lblNota.setText("<html><center>" + SIN_DATOS + " : todavia no llegan sus estadisticas"
                    + " (si salio de la partida o su computadora no tiene base de datos, no llegaran).</center></html>");
        }
        pack();
    }

    private void dibujarTabla() {
        tabla.removeAll();
        for (int c = 0; c < COLUMNAS.length; c++) {
            JLabel encabezado = new JLabel(COLUMNAS[c], c <= 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD));
            agregar(encabezado, c, 0);
        }
        List<JugadorDTO> jugadores = estado.jugadores();
        for (int i = 0; i < jugadores.size(); i++) {
            agregarFila(jugadores.get(i), mostradas.get(i), i + 1);
        }
        tabla.revalidate();
        tabla.repaint();
    }

    private void agregarFila(JugadorDTO j, EstadisticasDTO e, int fila) {
        ColorFicha color = j.getColor();
        boolean abandono = estado.abandono(color);
        agregar(new JLabel(new AvatarIcono(j.getAvatar(), abandono ? Color.GRAY : PaletaFichas.de(color),
                TAMANO_AVATAR)), 0, fila);

        boolean soyYo = color == estado.miColor();
        agregar(new JLabel("<html><b>" + escapar(j.getNombre()) + (soyYo ? " (tu)" : "") + "</b><br>"
                + PaletaFichas.nombre(color) + "</html>", SwingConstants.LEFT), 1, fila);

        JLabel resultado = new JLabel(resultado(color), SwingConstants.CENTER);
        resultado.setFont(resultado.getFont().deriveFont(Font.BOLD));
        resultado.setForeground(color == estado.ganador() ? PaletaFichas.de(color)
                : abandono ? Color.GRAY : Color.DARK_GRAY);
        agregar(resultado, 2, fila);

        agregar(centrado(abandono ? SIN_DATOS : estado.fichasEnMeta(color) + " / " + FICHAS_POR_JUGADOR), 3, fila);
        agregar(centrado(e == null ? SIN_DATOS : String.valueOf(e.jugadas())), 4, fila);
        agregar(centrado(e == null ? SIN_DATOS : String.valueOf(e.ganadas())), 5, fila);
        agregar(centrado(e == null ? SIN_DATOS : String.valueOf(e.perdidas())), 6, fila);
        agregar(centrado(e == null ? SIN_DATOS : String.valueOf(e.abandonadas())), 7, fila);
    }

    private String resultado(ColorFicha color) {
        if (color == estado.ganador()) {
            return "Gano";
        }
        return estado.abandono(color) ? "Abandono" : "Perdio";
    }

    private void agregar(JComponent c, int columna, int fila) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = columna;
        g.gridy = fila;
        g.insets = new Insets(6, 10, 6, 10);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = columna == 1 ? 1 : 0;
        tabla.add(c, g);
    }

    private static JLabel centrado(String texto) {
        return new JLabel(texto, SwingConstants.CENTER);
    }

    /** CU-05: la partida ya termino y el resultado ya se guardo; solo se cierra la aplicacion. */
    private void salir() {
        dispose();
        System.exit(0);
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
