package mx.itson.parchis.presentacion.pantallas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import mx.itson.parchis.dtos.InicioPartidaDTO;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.presentacion.componentes.AvatarIcono;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;


/**
 * Pantalla 02: sala de espera (CU-02 Iniciar partida).
 *
 * Muestra a los jugadores de la sala y si ya estan listos. Con el boton "Listo" el jugador
 * de esta computadora confirma. Cuando hay al menos 2 jugadores y todos confirmaron, la
 * partida inicia sola y la pantalla muestra quien empieza y el orden de los turnos.
 * Se revisa la sala cada medio segundo para ver lo que llega de las otras computadoras.
 */
public class PantallaSalaEspera extends JFrame {

    private static final Color COLOR_LISTO = new Color(0x2E7D32);

    private static final int REVISION_MS = 500;
    private static final int TAMANO_AVATAR = 96;

    private final ControlSala control;
    private final Navegador navegador;

    private final JLabel lblSaludo = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblContador = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblEstado = new JLabel("", SwingConstants.CENTER);
    private final JPanel panelLugares = new JPanel(new GridLayout(1, IFachadaSala.MAX_JUGADORES, 12, 0));
    private final JButton btnListo = new JButton("Listo");
    private final JLabel lblError = new JLabel(" ", SwingConstants.CENTER);

    private List<JugadorDTO> mostrados = null;
    private List<JugadorDTO> listosMostrados = null;
    /** CU-02: true cuando la pantalla ya mostro el inicio de la partida. */
    private boolean inicioMostrado = false;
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
                IFachadaSala.MAX_JUGADORES * (TAMANO_AVATAR + 12) + 16, TAMANO_AVATAR + 110));
        panelLugares.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        raiz.add(panelLugares, BorderLayout.CENTER);

        // Cada fila con su propia altura; el estado reserva lugar para el orden de turnos (3 lineas)
        JPanel abajo = new JPanel(new BorderLayout(0, 4));
        lblContador.setFont(lblContador.getFont().deriveFont(Font.BOLD));
        lblEstado.setPreferredSize(new java.awt.Dimension(1, 56));
        JPanel textos = new JPanel(new BorderLayout(0, 4));
        textos.add(lblContador, BorderLayout.NORTH);
        textos.add(lblEstado, BorderLayout.CENTER);
        abajo.add(textos, BorderLayout.NORTH);
        btnListo.setFont(btnListo.getFont().deriveFont(Font.BOLD, 16f));
        btnListo.setToolTipText("Confirma que estas listo para jugar");
        btnListo.addActionListener(e -> alConfirmarListo());
        getRootPane().setDefaultButton(btnListo);
        JPanel filaBoton = new JPanel();
        filaBoton.add(btnListo);
        abajo.add(filaBoton, BorderLayout.CENTER);
        lblError.setForeground(Color.RED);
        abajo.add(lblError, BorderLayout.SOUTH);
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
        if (!control.obtenerJugadores().equals(mostrados)
                || !control.obtenerJugadoresListos().equals(listosMostrados)
                || control.partidaIniciada() != inicioMostrado) {
            refrescar();
        }
    }

    /** CU-02: el jugador de esta computadora confirma que esta listo. */
    private void alConfirmarListo() {
        try {
            control.confirmarListo();
            lblError.setText(" ");
        } catch (SalaException ex) {
            lblError.setText(ex.getMessage());
        }
        refrescar();
    }

    private void refrescar() {
        mostrados = control.obtenerJugadores();
        listosMostrados = control.obtenerJugadoresListos();
        InicioPartidaDTO inicio = control.obtenerInicioPartida();
        JugadorDTO yo = control.getJugadorLocal();
        lblSaludo.setText(yo == null ? " " : "Hola, " + yo.getNombre() + ". Ya estas registrado.");

        panelLugares.removeAll();
        for (int i = 0; i < IFachadaSala.MAX_JUGADORES; i++) {
            panelLugares.add(i < mostrados.size() ? lugarOcupado(mostrados.get(i), yo, inicio) : lugarVacio());
        }
        panelLugares.revalidate();
        panelLugares.repaint();

        lblContador.setText("Jugadores: " + mostrados.size() + " / " + IFachadaSala.MAX_JUGADORES
                + "   -   Listos: " + listosMostrados.size() + " / " + mostrados.size());
        lblEstado.setText(textoEstado(inicio));

        boolean yoListo = control.localListo();
        btnListo.setEnabled(inicio == null && yo != null && !yoListo);
        btnListo.setText(yoListo || inicio != null ? "Listo (confirmado)" : "Listo");

        if (inicio != null && !inicioMostrado) {
            inicioMostrado = true;
            revision.stop();
            avisarInicio(inicio);
        }
    }

    /** Texto que explica en que paso va el CU-02. */
    private String textoEstado(InicioPartidaDTO inicio) {
        if (inicio != null) {
            return "<html><div style='text-align:center'><b>La partida inicio.</b> Empieza "
                    + escapar(inicio.getJugadorInicial().getNombre()) + ".<br>Orden de turnos: "
                    + escapar(ordenTexto(inicio, "   ")) + "</div></html>";
        }
        if (!control.hayJugadoresSuficientes()) {
            return "Se necesitan al menos " + IFachadaSala.MIN_JUGADORES
                    + " jugadores para iniciar. Esperando a mas jugadores...";
        }
        if (!control.localListo()) {
            return "Presiona \"Listo\" cuando estes preparado para jugar.";
        }
        return "Esperando a que todos los jugadores esten listos...";
    }

    /** CU-02: avisa a este jugador que la partida inicio y quien empieza. */
    private void avisarInicio(InicioPartidaDTO inicio) {
        JugadorDTO yo = control.getJugadorLocal();
        boolean empiezoYo = yo != null && yo.equals(inicio.getJugadorInicial());
        String mensaje = "La partida inicio.\n\n"
                + (empiezoYo ? "Te toca el primer turno." : "Empieza " + inicio.getJugadorInicial().getNombre() + ".")
                + "\n\nOrden de turnos (sentido horario):\n" + ordenTexto(inicio, "\n");
        control.obtenerControlPartida();
        // invokeLater: el aviso no detiene el refresco de la pantalla
        javax.swing.SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, mensaje,
                    "Parchis en red - Inicio de partida", JOptionPane.INFORMATION_MESSAGE);
            navegador.ir(Destino.TABLERO);
        });
    }

    private static String ordenTexto(InicioPartidaDTO inicio, String separador) {
        List<JugadorDTO> orden = inicio.getOrdenTurnos();
        return java.util.stream.IntStream.range(0, orden.size())
                .mapToObj(i -> (i + 1) + ". " + orden.get(i).getNombre()
                        + " (" + PaletaFichas.nombre(orden.get(i).getColor()) + ")")
                .collect(Collectors.joining(separador));
    }

    private JPanel lugarOcupado(JugadorDTO j, JugadorDTO yo, InicioPartidaDTO inicio) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        JLabel avatar = new JLabel(new AvatarIcono(j.getAvatar(), PaletaFichas.de(j.getColor()), TAMANO_AVATAR));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        boolean esMio = yo != null && yo.equals(j);
        JLabel nombre = new JLabel("<html><div style='text-align:center'>" + escapar(j.getNombre())
                + (esMio ? "<br><b>(tu)</b>" : "") + "</div></html>", SwingConstants.CENTER);
        nombre.setPreferredSize(new java.awt.Dimension(TAMANO_AVATAR, 40));
        JLabel color = new JLabel(PaletaFichas.nombre(j.getColor()), SwingConstants.CENTER);
        color.setForeground(PaletaFichas.de(j.getColor()));
        color.setFont(color.getFont().deriveFont(Font.BOLD));
        JLabel estado = new JLabel(textoLugar(j, inicio), SwingConstants.CENTER);
        boolean listo = control.estaListo(j) || inicio != null;
        estado.setForeground(listo ? COLOR_LISTO : Color.GRAY);
        estado.setFont(estado.getFont().deriveFont(Font.BOLD));
        JPanel pie = new JPanel(new GridLayout(2, 1, 0, 2));
        pie.add(color);
        pie.add(estado);
        p.add(avatar, BorderLayout.NORTH);
        p.add(nombre, BorderLayout.CENTER);
        p.add(pie, BorderLayout.SOUTH);
        if (inicio != null && j.equals(inicio.getJugadorInicial())) {
            // Se destaca al jugador que tiene el primer turno
            p.setBorder(BorderFactory.createLineBorder(PaletaFichas.de(j.getColor()), 3));
        }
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

    /** Estado de un jugador: listo o no, y su turno cuando la partida ya inicio. */
    private String textoLugar(JugadorDTO j, InicioPartidaDTO inicio) {
        if (inicio != null) {
            int turno = inicio.getOrdenTurnos().indexOf(j) + 1;
            return turno == 1 ? "Empieza" : "Turno " + turno;
        }
        return control.estaListo(j) ? "Listo" : "No esta listo";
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
