package com.comercioventas.app.ui;

import com.comercioventas.app.modelo.Categoria;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.servicios.ServicioTienda;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Dashboard principal (ventanas) del sistema Comercio / Ventas.
 * Comparte el mismo ServicioTienda (estructuras de datos propias) que el menú de consola.
 * Ejecutar: com.comercioventas.app.ui.VentanaPrincipal
 */
public class VentanaPrincipal extends JFrame {
    private static final String RUTA_XML = "tienda_datos.xml";

    private final ServicioTienda servicio;
    private final boolean salirAlCerrar;

    private final Color COLOR_AZUL = new Color(99, 102, 241);
    private final Color COLOR_VIOLETA = new Color(139, 92, 246);
    private final Color COLOR_VERDE = new Color(34, 197, 94);
    private final Color COLOR_ROJO = new Color(239, 68, 68);
    private final Color COLOR_FONDO = new Color(249, 250, 251);
    private final Color COLOR_BLANCO = Color.WHITE;
    private final Color COLOR_TEXTO = new Color(31, 41, 55);
    private final Color COLOR_TEXTO_CLARO = new Color(107, 114, 128);

    /** Abre el dashboard. Si salirAlCerrar es false (se abrió desde la consola) solo se cierra la ventana. */
    public static void abrir(ServicioTienda servicio, boolean salirAlCerrar) {
        SwingUtilities.invokeLater(() -> new VentanaPrincipal(servicio, salirAlCerrar).setVisible(true));
    }

    public VentanaPrincipal(ServicioTienda servicio, boolean salirAlCerrar) {
        super("Comercio / Ventas - Sistema de Gestión de Tienda");
        this.servicio = servicio;
        this.salirAlCerrar = salirAlCerrar;
        setSize(1000, 650);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_FONDO);
        if (salirAlCerrar) {
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { salirAplicacion(); }
            });
        } else {
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        }
        setLayout(new BorderLayout());
        add(crearBarraMenu(), BorderLayout.NORTH);
        add(crearPanelCentral(), BorderLayout.CENTER);
        add(crearPanelInferior(), BorderLayout.SOUTH);
    }

    // ================= MENÚ =================

    private JMenuBar crearBarraMenu() {
        JMenuBar barra = new JMenuBar();
        barra.setBackground(COLOR_BLANCO);
        barra.setBorder(new MatteBorder(0, 0, 1, 0, new Color(229, 231, 235)));

        JMenu menuTienda = new JMenu("Tienda");
        menuTienda.setFont(new Font("Arial", Font.PLAIN, 14));
        agregarItem(menuTienda, "Gestión de Productos", e -> abrirTienda(0));
        agregarItem(menuTienda, "Atención de Clientes", e -> abrirTienda(1));
        agregarItem(menuTienda, "Ventas e Historial", e -> abrirTienda(2));
        agregarItem(menuTienda, "Búsqueda Avanzada", e -> abrirBusqueda());
        agregarItem(menuTienda, "Asistente con IA", e -> abrirAsistente());

        JMenu menuSistema = new JMenu("Sistema");
        menuSistema.setFont(new Font("Arial", Font.PLAIN, 14));
        agregarItem(menuSistema, "Guardar XML", e -> guardar());
        agregarItem(menuSistema, "Cargar XML", e -> cargar());
        agregarItem(menuSistema, "Cargar datos de ejemplo", e -> {
            servicio.cargarDatosEjemplo();
            JOptionPane.showMessageDialog(this, "Datos de ejemplo cargados (8 productos y 3 clientes en la fila).");
        });
        menuSistema.addSeparator();
        agregarItem(menuSistema, "Salir", e -> salirAplicacion());

        barra.add(menuTienda);
        barra.add(Box.createHorizontalGlue());
        barra.add(menuSistema);
        return barra;
    }

    private void agregarItem(JMenu menu, String texto, ActionListener accion) {
        JMenuItem item = new JMenuItem(texto);
        item.addActionListener(accion);
        menu.add(item);
    }

    // ================= DASHBOARD =================

    private JPanel crearPanelCentral() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(COLOR_FONDO);
        panel.setBorder(new EmptyBorder(30, 30, 30, 30));
        panel.add(crearPanelTitulo(), BorderLayout.NORTH);
        panel.add(crearPanelModulos(), BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearPanelTitulo() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 5));
        panel.setBackground(COLOR_FONDO);

        JLabel titulo = new JLabel("Comercio / Ventas - Dashboard");
        titulo.setFont(new Font("Arial", Font.BOLD, 32));
        titulo.setForeground(COLOR_TEXTO);

        JLabel subtitulo = new JLabel("Simulación algorítmica de una tienda: inventario, atención y ventas");
        subtitulo.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitulo.setForeground(COLOR_TEXTO_CLARO);

        panel.add(titulo);
        panel.add(subtitulo);
        return panel;
    }

    private JPanel crearPanelModulos() {
        JPanel panel = new JPanel(new GridLayout(2, 3, 20, 20));
        panel.setBackground(COLOR_FONDO);

        panel.add(crearTarjetaModulo("Gestión de Productos",
                "Agrega, elimina, repone stock, ordena y busca productos del inventario",
                COLOR_AZUL, e -> abrirTienda(0)));
        panel.add(crearTarjetaModulo("Atención de Clientes",
                "Registra clientes en la fila y atiéndelos en orden de llegada",
                COLOR_ROJO, e -> abrirTienda(1)));
        panel.add(crearTarjetaModulo("Ventas e Historial",
                "Revisa las ventas, los reportes y deshace o rehace acciones",
                COLOR_VERDE, e -> abrirTienda(2)));
        panel.add(crearTarjetaModulo("Búsqueda Avanzada",
                "Busca productos por ID (árbol AVL o binaria) o por nombre",
                COLOR_VIOLETA, e -> abrirBusqueda()));
        panel.add(crearTarjetaModulo("Asistente con IA",
                "Pregunte en lenguaje natural: un modelo Transformer entiende la consulta y la ejecuta en la tienda",
                new Color(14, 165, 233), e -> abrirAsistente()));
        return panel;
    }

    private JPanel crearTarjetaModulo(String titulo, String descripcion, Color color, ActionListener accion) {
        JPanel tarjeta = new JPanel();
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBackground(COLOR_BLANCO);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1, true),
                new EmptyBorder(25, 20, 25, 20)));

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitulo.setForeground(COLOR_TEXTO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblDescripcion = new JLabel("<html>" + descripcion + "</html>");
        lblDescripcion.setFont(new Font("Arial", Font.PLAIN, 13));
        lblDescripcion.setForeground(COLOR_TEXTO_CLARO);
        lblDescripcion.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton boton = new JButton("Acceder");
        boton.setFont(new Font("Arial", Font.BOLD, 13));
        boton.setBackground(color);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setFocusPainted(false);
        boton.setBorderPainted(false);
        boton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(120, 35));
        boton.addActionListener(accion);
        boton.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { boton.setBackground(color.darker()); }
            @Override public void mouseExited(MouseEvent e) { boton.setBackground(color); }
        });

        tarjeta.add(lblTitulo);
        tarjeta.add(Box.createRigidArea(new Dimension(0, 10)));
        tarjeta.add(lblDescripcion);
        tarjeta.add(Box.createRigidArea(new Dimension(0, 20)));
        tarjeta.add(boton);

        tarjeta.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                tarjeta.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(color, 2, true), new EmptyBorder(24, 19, 24, 19)));
                tarjeta.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) {
                tarjeta.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(229, 231, 235), 1, true), new EmptyBorder(25, 20, 25, 20)));
                tarjeta.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseClicked(MouseEvent e) { boton.doClick(); }
        });
        return tarjeta;
    }

    private JPanel crearPanelInferior() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(COLOR_FONDO);
        panel.setBorder(new EmptyBorder(15, 30, 15, 30));

        JLabel lblAutor = new JLabel("ALGORITMOS Y ESTRUCTURA DE DATOS-DOCENTE:ROMULO WALTER CONDORI BUSTINCIO");
        lblAutor.setFont(new Font("Arial", Font.PLAIN, 12));
        lblAutor.setForeground(COLOR_TEXTO_CLARO);

        JLabel lblVersion = new JLabel("Comercio / Ventas - UTP 2026");
        lblVersion.setFont(new Font("Arial", Font.PLAIN, 12));
        lblVersion.setForeground(COLOR_TEXTO_CLARO);

        panel.add(lblAutor, BorderLayout.WEST);
        panel.add(lblVersion, BorderLayout.EAST);
        return panel;
    }

    // ================= ACCIONES =================

    private void abrirTienda(int pestana) {
        new VentanaTienda(this, servicio, pestana).setVisible(true);
    }

    private void abrirAsistente() {
        try {
            new VentanaAsistente(this, servicio).setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo iniciar el asistente de IA:\n" + ex.getMessage(),
                    "Asistente con IA", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void abrirBusqueda() {
        JTextField txt = new JTextField(15);
        JComboBox<String> modo = new JComboBox<>(new String[]{
                "ID (árbol AVL)", "ID (búsqueda binaria)", "Nombre (búsqueda secuencial)"});
        String[] cats = new String[Categoria.cantidad() + 1];
        cats[0] = "Todas";
        for (int i = 1; i <= Categoria.cantidad(); i++) cats[i] = Categoria.etiqueta(i);
        JComboBox<String> categoria = new JComboBox<>(cats);
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Texto a buscar:")); form.add(txt);
        form.add(new JLabel("Método:")); form.add(modo);
        form.add(new JLabel("Categoría:")); form.add(categoria);
        if (JOptionPane.showConfirmDialog(this, form, "Búsqueda de productos",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) return;

        String texto = txt.getText().trim();
        if (texto.isEmpty()) return;
        Producto[] res;
        if (modo.getSelectedIndex() == 2) {
            res = servicio.buscarPorNombre(texto);
        } else {
            Producto p = modo.getSelectedIndex() == 0 ? servicio.buscarPorId(texto) : servicio.buscarPorIdBinaria(texto);
            res = p == null ? new Producto[0] : new Producto[]{p};
        }
        res = servicio.filtrarPorCategoria(res, categoria.getSelectedIndex());
        StringBuilder sb = new StringBuilder("Resultados para: " + texto
                + (categoria.getSelectedIndex() > 0 ? "  (categoría: " + Categoria.nombre(categoria.getSelectedIndex()) + ")" : "")
                + "\n\n");
        if (res.length == 0) sb.append("No se encontraron resultados.");
        for (Producto p : res) sb.append(p).append('\n');

        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(620, 220));
        JOptionPane.showMessageDialog(this, scroll, "Resultados de búsqueda", JOptionPane.INFORMATION_MESSAGE);
    }

    private void guardar() {
        try {
            servicio.guardar();
            JOptionPane.showMessageDialog(this, "Datos guardados en " + servicio.getPersistencia().getRuta());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargar() {
        try {
            JOptionPane.showMessageDialog(this, servicio.cargar() ? "Datos cargados." : "El archivo todavía no existe.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void salirAplicacion() {
        if (!salirAlCerrar) { dispose(); return; }
        int r = JOptionPane.showConfirmDialog(this, "¿Guardar los datos antes de salir?", "Salir",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r == JOptionPane.CANCEL_OPTION || r == JOptionPane.CLOSED_OPTION) return;
        if (r == JOptionPane.YES_OPTION) {
            try { servicio.guardar(); }
            catch (Exception e) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        System.exit(0);
    }
}
