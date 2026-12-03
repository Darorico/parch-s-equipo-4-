package mx.itson.parchis.presentacion.pantallas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import mx.itson.parchis.dtos.ColorFicha;
import mx.itson.parchis.dtos.JugadorDTO;
import mx.itson.parchis.interfaces.IFachadaSala;
import mx.itson.parchis.interfaces.SalaException;
import mx.itson.parchis.presentacion.componentes.AvatarIcono;
import mx.itson.parchis.presentacion.componentes.SelectorAvatar;
import mx.itson.parchis.presentacion.control.ControlSala;
import mx.itson.parchis.presentacion.navegacion.Destino;
import mx.itson.parchis.presentacion.navegacion.Navegador;
import mx.itson.parchis.presentacion.recursos.PaletaFichas;

public class PantallaRegistro extends JFrame {

    private static final int REVISION_MS = 500;

    private final ControlSala control;
    private final Navegador navegador;

    private final JTextField txtNombre = new JTextField(20);
    private final JComboBox<ColorFicha> cmbColor = new JComboBox<>(ColorFicha.values());
    private final SelectorAvatar selectorAvatar = new SelectorAvatar();
    private final JButton btnRegistrar = new JButton("Registrar y entrar a la sala");
    private final JLabel lblError = new JLabel(" ");
    private final JLabel lblContador = new JLabel();
    private final DefaultListModel<JugadorDTO> modeloJugadores = new DefaultListModel<>();
    private final JList<JugadorDTO> listJugadores = new JList<>(modeloJugadores);


    private List<JugadorDTO> mostrados = List.of();
    /** CU-02: si la pantalla ya muestra que la partida inicio. */
    private boolean iniciadaMostrada = false;

    private final Timer revision = new Timer(REVISION_MS, e -> revisarSala());

    public PantallaRegistro(ControlSala control, Navegador navegador, String aviso) {
        this.control = control;
        this.navegador = navegador;
        construirPantalla();
        if (aviso != null && !aviso.isBlank()) {
            mostrarError(aviso);
        }
        refrescarJugadores();
        revision.start();
    }


    private void construirPantalla() {
        setTitle("Parchís en red - Registro de jugador");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel raiz = new JPanel(new GridBagLayout());
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(4, 0, 4, 0);

        JLabel titulo = new JLabel("Registro de jugador", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        raiz.add(titulo, c);

        raiz.add(new JLabel("Nombre:"), c);
        raiz.add(txtNombre, c);

        raiz.add(new JLabel("Color de ficha:"), c);
        cmbColor.setRenderer(new RenderColor());
        cmbColor.addActionListener(e -> selectorAvatar.setAro(PaletaFichas.de((ColorFicha) cmbColor.getSelectedItem())));
        selectorAvatar.setAro(PaletaFichas.de((ColorFicha) cmbColor.getSelectedItem()));
        raiz.add(cmbColor, c);

        raiz.add(new JLabel("Elige tu avatar:"), c);
        raiz.add(selectorAvatar, c);

        btnRegistrar.addActionListener(e -> alRegistrar());
        getRootPane().setDefaultButton(btnRegistrar);
        raiz.add(btnRegistrar, c);

        lblError.setForeground(Color.RED);
        lblError.setVerticalAlignment(SwingConstants.TOP);
        lblError.setPreferredSize(new Dimension(420, 40));
        raiz.add(lblError, c);

        raiz.add(lblContador, c);

        listJugadores.setCellRenderer(new RenderJugador());
        listJugadores.setVisibleRowCount(4);
        JScrollPane scroll = new JScrollPane(listJugadores);
        scroll.setPreferredSize(new Dimension(420, 4 * 50 + 6));
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        raiz.add(scroll, c);

        getContentPane().add(raiz, BorderLayout.CENTER);
        pack();
        setMinimumSize(getSize());
    }


    private void alRegistrar() {
        try {
            ColorFicha color = (ColorFicha) cmbColor.getSelectedItem();
            control.registrarJugador(txtNombre.getText(), color, selectorAvatar.getSeleccionado());
            revision.stop();
            navegador.ir(Destino.SALA_ESPERA);
        } catch (SalaException ex) {
            mostrarError(ex.getMessage());
            switch (ex.getMotivo()) {
                case DATOS_INCOMPLETOS, NOMBRE_REPETIDO -> txtNombre.requestFocusInWindow();
                case COLOR_OCUPADO -> cmbColor.requestFocusInWindow();
                case SALA_LLENA, PARTIDA_INICIADA -> btnRegistrar.setEnabled(false);
                default -> {
                    // los demas motivos no aplican al registro
                }
            }
            refrescarJugadores();
        } catch (RuntimeException ex) {
            mostrarError("No se pudo guardar el perfil. Revisa que MySQL este encendido y que "
                    + "config.properties sea correcto (" + ex.getMessage() + ")");
        }
    }

    private void mostrarError(String mensaje) {
        String seguro = mensaje.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        lblError.setText("<html>" + seguro + "</html>");
    }

    private void revisarSala() {
        if (!control.obtenerJugadores().equals(mostrados) || control.partidaIniciada() != iniciadaMostrada) {
            refrescarJugadores();
        }
        List<SalaException> avisos = control.registrosPerdidos();
        if (!avisos.isEmpty()) {
            mostrarError(avisos.stream().map(SalaException::getMessage).collect(Collectors.joining("\n")));
        }
    }

    private void refrescarJugadores() {
        mostrados = control.obtenerJugadores();
        modeloJugadores.clear();
        mostrados.forEach(modeloJugadores::addElement);
        lblContador.setText("Jugadores en la sala: " + mostrados.size() + " / " + IFachadaSala.MAX_JUGADORES);

        var libres = control.coloresDisponibles();
        ColorFicha elegido = (ColorFicha) cmbColor.getSelectedItem();
        if (!libres.isEmpty() && !libres.contains(elegido)) {
            cmbColor.setSelectedItem(libres.get(0));
        }

        // CU-02: cuando la partida inicia, la sala se cierra
        boolean iniciada = control.partidaIniciada();
        iniciadaMostrada = iniciada;
        btnRegistrar.setEnabled(!control.salaLlena() && !iniciada);
        if (iniciada) {
            mostrarError("La partida ya inicio. Ya no se pueden registrar jugadores.");
        }
        cmbColor.repaint();
    }

    @Override
    public void dispose() {
        revision.stop();
        super.dispose();
    }

    private final class RenderColor extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean seleccionado, boolean foco) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, seleccionado, foco);
            ColorFicha color = (ColorFicha) value;
            boolean ocupado = color != null && !control.coloresDisponibles().contains(color);
            l.setText(color == null ? "" : PaletaFichas.nombre(color) + (ocupado ? "  (ocupado)" : ""));
            l.setIcon(new CuadroColor(PaletaFichas.de(color)));
            return l;
        }
    }

    private static final class CuadroColor implements javax.swing.Icon {
        private final Color color;

        CuadroColor(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRoundRect(x, y, 14, 14, 4, 4);
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }

    private static final class RenderJugador extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean seleccionado, boolean foco) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, false, false);
            JugadorDTO j = (JugadorDTO) value;
            l.setIcon(new AvatarIcono(j.getAvatar(), PaletaFichas.de(j.getColor()), 44));
            l.setText("  " + j.getNombre() + "  -  " + PaletaFichas.nombre(j.getColor()));
            l.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
            return l;
        }
    }
}
