package com.comercioventas.app.ui;

import com.comercioventas.app.modelo.Accion;
import com.comercioventas.app.modelo.Categoria;
import com.comercioventas.app.estructuras.Arreglos;
import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.ItemPedido;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.modelo.Venta;
import com.comercioventas.app.servicios.ServicioTienda;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Ventana de trabajo (Swing) de la tienda: pestañas de Productos, Atención de clientes y Ventas.
 * Se abre desde las tarjetas del dashboard (VentanaPrincipal). Usa el mismo ServicioTienda que
 * el menú de consola, por lo que ambas interfaces comparten estructuras y datos.
 */
public class VentanaTienda extends JDialog {
    private static final Color AZUL = new Color(41, 128, 185);
    private static final Color VERDE = new Color(39, 174, 96);
    private static final Color ROJO = new Color(192, 57, 43);
    private static final Color OSCURO = new Color(44, 62, 80);

    private static final String[] METODOS_PRODUCTO = {"ID (árbol AVL)", "ID (binaria)", "Nombre (secuencial)"};
    private static final String[] METODOS_DNI = {"DNI (árbol AVL)", "DNI (binaria)", "DNI (secuencial)"};

    private final ServicioTienda servicio;

    private DefaultTableModel modeloProductos, modeloFila, modeloVentas, modeloPedido;
    private JTable tablaPedido, tablaVentas;
    private JLabel lblTotalPedido;
    private ItemPedido[] pedidoActual = new ItemPedido[0];   // carrito del cliente que se está registrando
    private JTextField txtBuscar, txtCliente, txtCantidad, txtDni;
    private JLabel lblEstadoDni, lblCategoriaBusqueda;
    private JComboBox<String> cbTipoBusqueda, cbModoBusqueda, cbCampo, cbAlgoritmo, cbOrden, cbProducto, cbVer, cbCategoria;
    private JLabel lblResumenProductos;
    private JTextArea areaMensajes, areaHistorial, areaResumen;
    private JButton btnDeshacer, btnRehacer;
    private Producto[] productosCombo = new Producto[0];

    public VentanaTienda(Frame parent, ServicioTienda servicio, int pestana) {
        super(parent, "Comercio / Ventas - Tienda", true);
        this.servicio = servicio;
        setSize(1000, 640);
        setMinimumSize(new Dimension(850, 520));
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setJMenuBar(crearMenu());

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pestanas.addTab("Productos", crearPanelProductos());
        pestanas.addTab("Atención de clientes", crearPanelAtencion());
        pestanas.addTab("Ventas e historial", crearPanelVentas());
        pestanas.setSelectedIndex(pestana);
        add(pestanas);
        refrescar();
    }

    // ================= CONSTRUCCIÓN DE PANELES =================

    private JMenuBar crearMenu() {
        JMenuBar barra = new JMenuBar();
        JMenu archivo = new JMenu("Archivo");
        JMenuItem guardar = new JMenuItem("Guardar XML");
        JMenuItem cargar = new JMenuItem("Cargar XML");
        JMenuItem ejemplo = new JMenuItem("Cargar datos de ejemplo");
        JMenuItem cerrar = new JMenuItem("Cerrar ventana");
        guardar.addActionListener(e -> guardar());
        cargar.addActionListener(e -> cargar());
        ejemplo.addActionListener(e -> { servicio.cargarDatosEjemplo(); mensaje("Datos de ejemplo cargados."); refrescar(); });
        cerrar.addActionListener(e -> dispose());
        archivo.add(guardar); archivo.add(cargar); archivo.add(ejemplo); archivo.addSeparator(); archivo.add(cerrar);
        barra.add(archivo);
        return barra;
    }

    private JPanel crearPanelProductos() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel arriba = new JPanel(new GridLayout(4, 1, 0, 6));
        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        fila1.add(boton("Agregar", VERDE, e -> agregarProducto()));
        fila1.add(boton("Eliminar", ROJO, e -> eliminarProducto()));
        fila1.add(boton("Reponer stock", AZUL, e -> reponerStock()));
        fila1.add(boton("Ver todo", OSCURO, e -> verTodo()));

        // Búsqueda avanzada: texto a buscar + tipo (Producto / DNI) + método (+ categoría solo si es Producto)
        JPanel filaBusq = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filaBusq.add(new JLabel("Texto a buscar:"));
        txtBuscar = new JTextField(12);
        filaBusq.add(txtBuscar);
        filaBusq.add(new JLabel("Tipo:"));
        cbTipoBusqueda = new JComboBox<>(new String[]{"Producto", "DNI de cliente"});
        filaBusq.add(cbTipoBusqueda);
        filaBusq.add(new JLabel("Método:"));
        cbModoBusqueda = new JComboBox<>(METODOS_PRODUCTO);
        filaBusq.add(cbModoBusqueda);
        lblCategoriaBusqueda = new JLabel("Categoría:");
        filaBusq.add(lblCategoriaBusqueda);
        String[] cats = new String[Categoria.cantidad() + 1];
        cats[0] = "Todas";
        for (int i = 1; i <= Categoria.cantidad(); i++) cats[i] = Categoria.etiqueta(i);
        cbCategoria = new JComboBox<>(cats);
        cbCategoria.addActionListener(e -> verProductos());   // el filtro se aplica al instante
        filaBusq.add(cbCategoria);
        filaBusq.add(boton("Buscar", OSCURO, e -> buscar()));
        txtBuscar.addActionListener(e -> buscar());
        cbTipoBusqueda.addActionListener(e -> cambiarTipoBusqueda());

        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        fila2.add(new JLabel("Ordenar por:"));
        cbCampo = new JComboBox<>(new String[]{"ID", "Nombre", "Precio", "Stock"});
        cbAlgoritmo = new JComboBox<>(new String[]{"Burbuja", "Inserción", "QuickSort"});
        cbAlgoritmo.setSelectedIndex(2);
        cbOrden = new JComboBox<>(new String[]{"Ascendente", "Descendente"});
        fila2.add(cbCampo); fila2.add(new JLabel("con")); fila2.add(cbAlgoritmo); fila2.add(cbOrden);
        fila2.add(boton("Ordenar", AZUL, e -> ordenar()));
        JPanel fila3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        fila3.add(new JLabel("Mostrar:"));
        cbVer = new JComboBox<>(new String[]{"Orden de ingreso (lista doble circular)",
                "Orden inverso (lista hacia atrás)", "Ordenados por ID (recorrido del árbol AVL)"});
        fila3.add(cbVer);
        fila3.add(boton("Mostrar", AZUL, e -> verProductos()));
        fila3.add(boton("Stock bajo...", ROJO, e -> stockBajo()));
        arriba.add(fila1);
        arriba.add(filaBusq);
        arriba.add(fila2);
        arriba.add(fila3);

        modeloProductos = modelo("ID", "Nombre", "Categoría", "Precio (S/)", "Stock");
        JTable tabla = new JTable(modeloProductos);
        tabla.setRowHeight(26);
        lblResumenProductos = new JLabel(" ");
        lblResumenProductos.setFont(new Font("Segoe UI", Font.BOLD, 13));

        panel.add(arriba, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(lblResumenProductos, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelAtencion() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        txtDni = new JTextField(9);
        txtCliente = new JTextField(16);
        lblEstadoDni = new JLabel(" ");
        lblEstadoDni.setFont(new Font("Segoe UI", Font.BOLD, 12));
        txtDni.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { actualizarEstadoDni(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { actualizarEstadoDni(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { actualizarEstadoDni(); }
        });
        cbProducto = new JComboBox<>();
        cbProducto.setPrototypeDisplayValue("P000 - Producto de ejemplo largo (stock 000)");
        txtCantidad = new JTextField("1", 4);
        JPanel filaCliente = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filaCliente.add(new JLabel("DNI:")); filaCliente.add(txtDni);
        filaCliente.add(new JLabel("Nombre y apellido:")); filaCliente.add(txtCliente);
        filaCliente.add(lblEstadoDni);
        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        fila1.add(new JLabel("Producto:")); fila1.add(cbProducto);
        fila1.add(new JLabel("Cant.:")); fila1.add(txtCantidad);
        fila1.add(boton("Agregar al pedido", AZUL, e -> agregarAlPedido()));
        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        fila2.add(boton("Quitar seleccionado", ROJO, e -> quitarDelPedido()));
        fila2.add(boton("Registrar en la fila", VERDE, e -> registrarCliente()));
        fila2.add(boton("Atender siguiente", OSCURO, e -> atender()));
        JPanel form = new JPanel(new GridLayout(3, 1, 0, 4));
        form.add(filaCliente);
        form.add(fila1);
        form.add(fila2);

        modeloPedido = modelo("Producto", "Cant.", "Precio (S/)", "Subtotal (S/)");
        tablaPedido = new JTable(modeloPedido);
        tablaPedido.setRowHeight(24);
        lblTotalPedido = new JLabel("Total del pedido: S/ 0.00");
        lblTotalPedido.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JPanel panelPedido = new JPanel(new BorderLayout(4, 4));
        panelPedido.setBorder(BorderFactory.createTitledBorder("Pedido del cliente (agregue uno o varios productos)"));
        panelPedido.add(new JScrollPane(tablaPedido), BorderLayout.CENTER);
        panelPedido.add(lblTotalPedido, BorderLayout.SOUTH);

        modeloFila = modelo("Turno", "DNI", "Cliente", "Productos", "Unid.", "Total est. (S/)");
        JTable tabla = new JTable(modeloFila);
        tabla.setRowHeight(24);
        JPanel panelFila = new JPanel(new BorderLayout());
        panelFila.setBorder(BorderFactory.createTitledBorder("Fila de clientes (el turno 1 es el siguiente)"));
        panelFila.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelPedido, panelFila);
        split.setResizeWeight(0.4);

        areaMensajes = new JTextArea(5, 40);
        areaMensajes.setEditable(false);
        areaMensajes.setLineWrap(true);
        areaMensajes.setWrapStyleWord(true);
        areaMensajes.setBorder(BorderFactory.createTitledBorder("Mensajes"));

        panel.add(form, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        panel.add(new JScrollPane(areaMensajes), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelVentas() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        btnDeshacer = boton("Deshacer", ROJO, e -> deshacer());
        btnRehacer = boton("Rehacer", AZUL, e -> rehacer());
        botones.add(btnDeshacer);
        botones.add(btnRehacer);
        botones.add(boton("Emitir boleta", VERDE, e -> emitirBoleta()));
        botones.add(boton("Anular boleta", ROJO, e -> anularBoleta()));
        botones.add(boton("Historial de cliente (DNI)", AZUL, e -> historialPorDni()));

        modeloVentas = modelo("ID", "Fecha", "DNI", "Cliente", "Productos", "Unid.", "Total (S/)", "Estado");
        tablaVentas = new JTable(modeloVentas);
        tablaVentas.setRowHeight(26);
        tablaVentas.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int fila, int col) {
                Component c = super.getTableCellRendererComponent(t, val, sel, foc, fila, col);
                boolean anulada = "ANULADA".equals(String.valueOf(t.getValueAt(fila, t.getColumnCount() - 1)));
                c.setForeground(anulada ? (sel ? Color.WHITE : ROJO) : (sel ? t.getSelectionForeground() : t.getForeground()));
                return c;
            }
        });
        JTable tabla = tablaVentas;

        areaHistorial = new JTextArea(7, 40);
        areaHistorial.setEditable(false);
        areaHistorial.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaHistorial.setBorder(BorderFactory.createTitledBorder("Historial de acciones (más reciente primero)"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tabla), new JScrollPane(areaHistorial));
        split.setResizeWeight(0.65);

        areaResumen = new JTextArea(6, 40);
        areaResumen.setEditable(false);
        areaResumen.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaResumen.setBorder(BorderFactory.createTitledBorder("Resumen"));

        panel.add(botones, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        panel.add(areaResumen, BorderLayout.SOUTH);
        return panel;
    }

    // ================= ACCIONES =================

    private void agregarProducto() {
        JTextField nombre = new JTextField(), precio = new JTextField(), stock = new JTextField("0");
        String[] opciones = new String[Categoria.cantidad()];
        for (int i = 1; i <= Categoria.cantidad(); i++) opciones[i - 1] = Categoria.etiqueta(i);
        JComboBox<String> cat = new JComboBox<>(opciones);
        JLabel lblId = new JLabel();
        lblId.setFont(new Font("Segoe UI", Font.BOLD, 14));
        Runnable actualizarId = () -> {
            String id = servicio.previsualizarId(cat.getSelectedIndex() + 1);
            lblId.setText(id == null ? "(sin números disponibles)" : id);
        };
        cat.addActionListener(e -> actualizarId.run());
        actualizarId.run();

        JPanel p = new JPanel(new GridLayout(5, 2, 6, 6));
        p.add(new JLabel("Nombre:")); p.add(nombre);
        p.add(new JLabel("Categoría:")); p.add(cat);
        p.add(new JLabel("ID asignado (automático):")); p.add(lblId);
        p.add(new JLabel("Precio (S/):")); p.add(precio);
        p.add(new JLabel("Stock:")); p.add(stock);
        if (JOptionPane.showConfirmDialog(this, p, "Nuevo producto", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            double pr = Double.parseDouble(precio.getText().trim().replace(',', '.'));
            int st = Integer.parseInt(stock.getText().trim());
            String error = servicio.agregarProducto(nombre.getText(), cat.getSelectedIndex() + 1, pr, st);
            if (error != null) { error(error); return; }
            refrescar();
            JOptionPane.showMessageDialog(this, "Producto agregado con ID " + servicio.getUltimoIdAsignado() + ".",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            error("Precio o stock con formato inválido.");
        }
    }

    private void eliminarProducto() {
        String id = pedirTexto("ID del producto a eliminar:");
        if (id == null) return;
        Producto p = servicio.buscarPorId(id);
        if (p == null) { error("No existe un producto con ese ID."); return; }
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar " + p.getNombre() + "?", "Confirmar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String error = servicio.eliminarProducto(id);
        if (error != null) error(error); else refrescar();
    }

    private void reponerStock() {
        String id = pedirTexto("ID del producto:");
        if (id == null) return;
        String cant = pedirTexto("Unidades a agregar:");
        if (cant == null) return;
        try {
            String error = servicio.reponerStock(id, Integer.parseInt(cant.trim()));
            if (error != null) error(error); else refrescar();
        } catch (NumberFormatException ex) {
            error("Cantidad inválida.");
        }
    }

    /** Cambia los métodos disponibles y muestra la categoría solo cuando se busca un producto. */
    private void cambiarTipoBusqueda() {
        boolean producto = cbTipoBusqueda.getSelectedIndex() == 0;
        cbModoBusqueda.setModel(new DefaultComboBoxModel<>(producto ? METODOS_PRODUCTO : METODOS_DNI));
        lblCategoriaBusqueda.setVisible(producto);
        cbCategoria.setVisible(producto);
        if (!producto && cbCategoria.getSelectedIndex() != 0) cbCategoria.setSelectedIndex(0);   // quita el filtro oculto
        txtBuscar.setText("");
    }

    private void buscar() {
        String texto = txtBuscar.getText().trim();
        if (cbTipoBusqueda.getSelectedIndex() == 1) { buscarCliente(texto); return; }
        if (texto.isEmpty()) { refrescar(); return; }
        Producto[] res;
        int modo = cbModoBusqueda.getSelectedIndex();
        if (modo == 2) {
            res = servicio.buscarPorNombre(texto);
        } else {
            Producto p = (modo == 0) ? servicio.buscarPorId(texto) : servicio.buscarPorIdBinaria(texto);
            res = (p == null) ? new Producto[0] : new Producto[]{p};
        }
        int mostrados = mostrarProductos(res);
        if (mostrados == 0) {
            error(cbCategoria.getSelectedIndex() == 0 ? "No se encontraron resultados."
                    : "No se encontraron resultados en la categoría elegida (filtro activo: "
                      + cbCategoria.getSelectedItem() + ").");
        }
    }

    /** Búsqueda de un cliente por DNI (AVL, binaria o secuencial) y muestra su historial de compras. */
    private void buscarCliente(String texto) {
        String dni = ServicioTienda.limpiarDni(texto);
        if (!ClienteRegistrado.dniValido(dni)) { error("El DNI debe tener exactamente 8 dígitos numéricos."); return; }
        int modo = cbModoBusqueda.getSelectedIndex();
        ClienteRegistrado c = modo == 0 ? servicio.buscarClientePorDni(dni)
                : modo == 1 ? servicio.buscarClientePorDniBinaria(dni)
                : servicio.buscarClientePorDniSecuencial(dni);
        if (c == null) { error("No hay ningún cliente registrado con el DNI " + dni + "."); return; }
        mostrarHistorialCliente(c);
    }

    /** Pide un DNI y muestra el historial de compras de ese cliente. */
    private void historialPorDni() {
        String t = pedirTexto("DNI del cliente (8 dígitos):");
        if (t == null) return;
        String dni = ServicioTienda.limpiarDni(t);
        if (!ClienteRegistrado.dniValido(dni)) { error("El DNI debe tener exactamente 8 dígitos numéricos."); return; }
        ClienteRegistrado c = servicio.buscarClientePorDni(dni);
        if (c == null) { error("No hay ningún cliente registrado con el DNI " + dni + "."); return; }
        mostrarHistorialCliente(c);
    }

    private void mostrarHistorialCliente(ClienteRegistrado c) {
        Venta[] compras = servicio.ventasDeCliente(c.getDni());
        DefaultTableModel m = modelo("Boleta", "Fecha", "Productos", "Unid.", "Total (S/)", "Estado");
        for (Venta v : compras) {
            m.addRow(new Object[]{v.getId(), v.fechaTexto(), v.resumenProductos(), v.getCantidad(),
                    String.format("%.2f", v.getTotal()), v.isAnulada() ? "ANULADA" : "Válida"});
        }
        JTable tabla = new JTable(m);
        tabla.setRowHeight(24);
        JLabel cabecera = new JLabel(String.format("<html><b>%s</b> &nbsp;|&nbsp; DNI %s &nbsp;|&nbsp; %d compra(s) &nbsp;|&nbsp; Total gastado: S/ %.2f (sin boletas anuladas)</html>",
                c.getNombre(), c.getDni(), servicio.comprasValidasDeCliente(c.getDni()), servicio.totalGastadoPorCliente(c.getDni())));
        cabecera.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(cabecera, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(tabla);
        sp.setPreferredSize(new Dimension(720, 260));
        p.add(sp, BorderLayout.CENTER);
        if (compras.length == 0) p.add(new JLabel("Este cliente todavía no tiene compras."), BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, p, "Historial de compras", JOptionPane.PLAIN_MESSAGE);
    }

    /** Al escribir el DNI: si ya está registrado, muestra su nombre y apellido automáticamente. */
    private void actualizarEstadoDni() {
        String dni = ServicioTienda.limpiarDni(txtDni.getText());
        if (dni.isEmpty()) {
            txtCliente.setEditable(true);
            lblEstadoDni.setText(" ");
        } else if (!ClienteRegistrado.dniValido(dni)) {
            txtCliente.setEditable(true);
            lblEstadoDni.setForeground(Color.GRAY);
            lblEstadoDni.setText("Faltan dígitos (" + Math.min(dni.length(), 8) + "/8)");
        } else {
            ClienteRegistrado c = servicio.buscarClientePorDni(dni);
            if (c != null) {
                txtCliente.setText(c.getNombre());
                txtCliente.setEditable(false);
                lblEstadoDni.setForeground(VERDE);
                lblEstadoDni.setText("Cliente registrado (" + servicio.comprasValidasDeCliente(dni) + " compra(s))");
            } else {
                if (!txtCliente.isEditable()) txtCliente.setText("");
                txtCliente.setEditable(true);
                lblEstadoDni.setForeground(AZUL);
                lblEstadoDni.setText("DNI nuevo: escriba nombre y apellido");
            }
        }
    }

    private void ordenar() {
        int[] campos = {ServicioTienda.POR_ID, ServicioTienda.POR_NOMBRE, ServicioTienda.POR_PRECIO, ServicioTienda.POR_STOCK};
        int[] algs = {ServicioTienda.BURBUJA, ServicioTienda.INSERCION, ServicioTienda.QUICKSORT};
        mostrarProductos(servicio.ordenados(campos[cbCampo.getSelectedIndex()], algs[cbAlgoritmo.getSelectedIndex()],
                cbOrden.getSelectedIndex() == 0));
    }

    /** Quita la búsqueda y el filtro de categoría y muestra todo. */
    private void verTodo() {
        txtBuscar.setText("");
        if (cbCategoria.getSelectedIndex() != 0) cbCategoria.setSelectedIndex(0);   // dispara verProductos()
        else verProductos();
    }

    private void verProductos() {
        switch (cbVer.getSelectedIndex()) {
            case 1:  mostrarProductos(servicio.listarInverso()); break;
            case 2:  mostrarProductos(servicio.listarPorIdAVL()); break;
            default: mostrarProductos(servicio.listar()); break;
        }
    }

    private void stockBajo() {
        String t = pedirTexto("Mostrar productos con stock menor o igual a:");
        if (t == null) return;
        try { mostrarProductos(servicio.stockBajo(Integer.parseInt(t.trim()))); }
        catch (NumberFormatException ex) { error("Ingrese un número entero válido."); }
    }

    /** Suma un producto al pedido actual (si ya estaba, junta las cantidades). */
    private void agregarAlPedido() {
        int i = cbProducto.getSelectedIndex();
        if (i < 0 || i >= productosCombo.length) { error("No hay productos registrados."); return; }
        Producto p = productosCombo[i];
        int cant;
        try { cant = Integer.parseInt(txtCantidad.getText().trim()); }
        catch (NumberFormatException ex) { error("Cantidad inválida."); return; }
        if (cant <= 0) { error("La cantidad debe ser mayor que 0."); return; }
        int pos = -1;
        for (int k = 0; k < pedidoActual.length; k++) if (pedidoActual[k].getIdProducto().equals(p.getId())) pos = k;
        int yaPedido = pos < 0 ? 0 : pedidoActual[pos].getCantidad();
        if (yaPedido + cant > p.getStock()) {
            error("No alcanza el stock de " + p.getNombre() + ": hay " + p.getStock()
                    + (yaPedido > 0 ? " y ya lleva " + yaPedido + " en el pedido." : "."));
            return;
        }
        if (pos < 0) pedidoActual = Arreglos.agregar(pedidoActual, new ItemPedido(p.getId(), cant));
        else pedidoActual[pos] = new ItemPedido(p.getId(), yaPedido + cant);
        txtCantidad.setText("1");
        refrescarPedido();
    }

    private void quitarDelPedido() {
        int fila = tablaPedido.getSelectedRow();
        if (fila < 0) { error("Seleccione en la tabla el producto que desea quitar del pedido."); return; }
        pedidoActual = Arreglos.quitar(pedidoActual, fila);
        refrescarPedido();
    }

    private void refrescarPedido() {
        modeloPedido.setRowCount(0);
        for (ItemPedido it : pedidoActual) {
            Producto p = servicio.buscarPorId(it.getIdProducto());
            double precio = p == null ? 0 : p.getPrecio();
            modeloPedido.addRow(new Object[]{p == null ? it.getIdProducto() : p.getId() + " - " + p.getNombre(),
                    it.getCantidad(), String.format("%.2f", precio), String.format("%.2f", precio * it.getCantidad())});
        }
        lblTotalPedido.setText(String.format("Total del pedido: S/ %.2f", servicio.totalPedido(pedidoActual)));
    }

    private void registrarCliente() {
        String err = servicio.registrarCliente(txtDni.getText(), txtCliente.getText(), pedidoActual);
        if (err != null) { error(err); return; }
        txtDni.setText("");
        txtCliente.setText("");
        txtCliente.setEditable(true);
        txtCantidad.setText("1");
        pedidoActual = new ItemPedido[0];
        mensaje("Cliente agregado a la fila con su pedido.");
        refrescar();
    }

    private void atender() {
        mensaje(servicio.atenderSiguiente());
        refrescar();
    }

    /** Boleta de la venta seleccionada en la tabla; si no hay selección, pide el número (001, 2, 010...). */
    private void emitirBoleta() {
        String numero;
        int fila = tablaVentas.getSelectedRow();
        if (fila >= 0) {
            numero = String.valueOf(modeloVentas.getValueAt(fila, 0));
        } else {
            numero = pedirTexto("Número de boleta (ej. 001, 2, 010):");
            if (numero == null) return;
        }
        String boleta = servicio.emitirBoleta(numero);
        if (boleta == null) { error("No existe una venta con el número " + numero + "."); return; }
        JTextArea area = new JTextArea(boleta);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(520, 420));
        JOptionPane.showMessageDialog(this, scroll, "Boleta", JOptionPane.PLAIN_MESSAGE);
    }

    /** Anula la boleta seleccionada (o pide el número): devuelve el stock y la deja marcada como ANULADA en el historial. */
    private void anularBoleta() {
        String numero;
        int fila = tablaVentas.getSelectedRow();
        if (fila >= 0) {
            numero = String.valueOf(modeloVentas.getValueAt(fila, 0));
        } else {
            numero = pedirTexto("Número de boleta a anular (ej. 001, 2, 010):");
            if (numero == null) return;
        }
        Venta v = servicio.buscarVentaPorNumero(numero);
        if (v == null) { error("No existe una venta con el número " + numero + "."); return; }
        if (v.isAnulada()) { error("La boleta " + v.getId() + " ya está anulada."); return; }
        if (JOptionPane.showConfirmDialog(this, "¿Anular la boleta " + v.getId() + " de " + v.getCliente()
                + " por S/ " + String.format("%.2f", v.getTotal()) + "?\nSe devolverá el stock de sus productos y la boleta quedará "
                + "en el historial como ANULADA.", "Anular boleta", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        String err = servicio.anularVenta(numero);
        if (err != null) { error(err); return; }
        mensaje("Boleta " + v.getId() + " anulada. Stock repuesto.");
        refrescar();
    }

    private void deshacer() {
        String r = servicio.deshacer();
        if (r == null) error("No hay acciones para deshacer."); else { mensaje("Deshecho: " + r); refrescar(); }
    }

    private void rehacer() {
        String r = servicio.rehacer();
        if (r == null) error("No hay acciones para rehacer."); else { mensaje("Rehecho: " + r); refrescar(); }
    }

    private void guardar() {
        try { servicio.guardar(); mensaje("Datos guardados en " + servicio.getPersistencia().getRuta()); }
        catch (Exception e) { error("No se pudo guardar: " + e.getMessage()); }
    }

    private void cargar() {
        try {
            if (servicio.cargar()) { mensaje("Datos cargados."); refrescar(); }
            else error("El archivo todavía no existe.");
        } catch (Exception e) { error("No se pudo cargar: " + e.getMessage()); }
    }

    // ================= REFRESCO DE PANTALLA =================

    private void refrescar() {
        mostrarProductos(servicio.listar());

        productosCombo = servicio.listar();
        cbProducto.removeAllItems();
        for (Producto p : productosCombo) {
            cbProducto.addItem(p.getId() + " - " + p.getNombre() + " (stock " + p.getStock() + ")");
        }

        modeloFila.setRowCount(0);
        Cliente[] fila = servicio.clientesEnCola();
        for (int i = 0; i < fila.length; i++) {
            modeloFila.addRow(new Object[]{i + 1, fila[i].getDni().isEmpty() ? "-" : fila[i].getDni(),
                    fila[i].getNombre(), servicio.descripcionPedido(fila[i]),
                    fila[i].cantidadTotal(), String.format("%.2f", servicio.totalPedido(fila[i]))});
        }
        refrescarPedido();

        modeloVentas.setRowCount(0);
        for (Venta v : servicio.listarVentas()) {
            modeloVentas.addRow(new Object[]{v.getId(), v.fechaTexto(), v.getDni().isEmpty() ? "-" : v.getDni(),
                    v.getCliente(), v.resumenProductos(),
                    v.getCantidad(), String.format("%.2f", v.getTotal()), v.isAnulada() ? "ANULADA" : "Válida"});
        }

        StringBuilder sb = new StringBuilder();
        for (Accion a : servicio.historial()) sb.append(a).append('\n');
        areaHistorial.setText(sb.toString());
        areaHistorial.setCaretPosition(0);

        btnDeshacer.setEnabled(servicio.puedeDeshacer());
        btnRehacer.setEnabled(servicio.puedeRehacer());

        String top = servicio.productoMasVendido();
        areaResumen.setText(String.format(
                "Productos registrados : %d%nAltura del árbol AVL  : %d%nValor del inventario  : S/ %.2f (cálculo recursivo)%n"
                + "Ventas realizadas     : %d (boletas anuladas: %d)%nTotal vendido         : S/ %.2f%nProducto más vendido  : %s",
                servicio.cantidadProductos(), servicio.alturaArbol(), servicio.valorInventario(),
                servicio.cantidadVentas() - servicio.cantidadAnuladas(), servicio.cantidadAnuladas(),
                servicio.totalVendido(), top == null ? "-" : top));
    }

    /** Muestra el arreglo aplicando el filtro de categoría activo. Devuelve cuántos mostró. */
    private int mostrarProductos(Producto[] arr) {
        int cat = cbCategoria == null ? 0 : cbCategoria.getSelectedIndex();
        Producto[] visibles = servicio.filtrarPorCategoria(arr, cat);
        modeloProductos.setRowCount(0);
        for (Producto p : visibles) {
            modeloProductos.addRow(new Object[]{p.getId(), p.getNombre(), p.getCategoria(),
                    String.format("%.2f", p.getPrecio()), p.getStock()});
        }
        String filtro = Categoria.esValida(cat) ? "   |   Filtro: " + Categoria.nombre(cat) : "";
        lblResumenProductos.setText(String.format("Mostrando %d de %d productos%s   |   Valor del inventario: S/ %.2f   |   Altura del AVL: %d",
                visibles.length, servicio.cantidadProductos(), filtro, servicio.valorInventario(), servicio.alturaArbol()));
        return visibles.length;
    }

    // ================= AUXILIARES =================

    private JButton boton(String texto, Color color, java.awt.event.ActionListener accion) {
        JButton b = new JButton(texto);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.addActionListener(accion);
        return b;
    }

    private DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private String pedirTexto(String msg) {
        String r = JOptionPane.showInputDialog(this, msg);
        return (r == null || r.trim().isEmpty()) ? null : r.trim();
    }

    private void mensaje(String texto) { if (areaMensajes != null) areaMensajes.setText(texto); }

    private void error(String texto) {
        JOptionPane.showMessageDialog(this, texto, "Aviso", JOptionPane.WARNING_MESSAGE);
    }
}
