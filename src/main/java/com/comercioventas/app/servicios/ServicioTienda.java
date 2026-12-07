package com.comercioventas.app.servicios;

import com.comercioventas.app.algoritmos.Busqueda;
import com.comercioventas.app.algoritmos.Ordenamiento;
import com.comercioventas.app.estructuras.Criterio;
import com.comercioventas.app.estructuras.arbol.ArbolAVL;
import com.comercioventas.app.estructuras.cola.Cola;
import com.comercioventas.app.estructuras.lista.ListaDobleCircular;
import com.comercioventas.app.estructuras.pila.Pila;
import com.comercioventas.app.modelo.Accion;
import com.comercioventas.app.modelo.Categoria;
import com.comercioventas.app.estructuras.Arreglos;
import com.comercioventas.app.modelo.Boleta;
import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.ItemPedido;
import com.comercioventas.app.modelo.LineaVenta;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.modelo.Venta;
import com.comercioventas.app.persistencia.PersistenciaXML;

/**
 * Lógica de negocio de la tienda: inventario, fila de clientes, ventas y deshacer/rehacer.
 *
 * Estructuras de datos propias (sin java.util):
 *  - ListaDobleCircular : productos (orden de ingreso) y ventas
 *  - ArbolAVL           : índice de productos por ID y directorio de clientes por DNI (búsqueda O(log n))
 *  - Cola               : fila de clientes (FIFO)
 *  - Pila               : historial para Deshacer / Rehacer
 * Algoritmos: burbuja, inserción y quickSort (recursivo); búsqueda secuencial y binaria (recursiva);
 * valor del inventario calculado con recursividad.
 */
public class ServicioTienda {
    // Campos por los que se puede ordenar
    public static final int POR_ID = 1, POR_NOMBRE = 2, POR_PRECIO = 3, POR_STOCK = 4;
    // Algoritmos de ordenamiento disponibles
    public static final int BURBUJA = 1, INSERCION = 2, QUICKSORT = 3;

    private final ListaDobleCircular<Producto> productos = new ListaDobleCircular<>();
    private final ArbolAVL<Producto> indice = new ArbolAVL<>();
    /** Directorio de clientes registrados, indexado por DNI (8 dígitos). */
    private final ArbolAVL<ClienteRegistrado> clientes = new ArbolAVL<>();
    private final Cola<Cliente> cola = new Cola<>();
    private final ListaDobleCircular<Venta> ventas = new ListaDobleCircular<>();
    private final Pila<Accion> pilaDeshacer = new Pila<>();
    private final Pila<Accion> pilaRehacer = new Pila<>();
    private final PersistenciaXML persistencia;
    private int contadorVentas = 0;
    /** Último número entregado por categoría (índice 1..N). Nunca baja salvo al deshacer el último agregado. */
    private final int[] contadores = new int[Categoria.cantidad() + 1];
    private String ultimoIdAsignado = null;

    public ServicioTienda(String rutaXML) {
        this.persistencia = new PersistenciaXML(rutaXML);
    }

    public PersistenciaXML getPersistencia() { return persistencia; }

    private static String norm(String id) { return id == null ? "" : id.trim().toUpperCase(); }

    // ================= PRODUCTOS =================

    /** ID que recibiría el próximo producto de la categoría (sin reservarlo), o null si ya no quedan números. */
    public String previsualizarId(int numCategoria) {
        int n = siguienteNumero(numCategoria);
        return n < 0 ? null : Categoria.formatearId(numCategoria, n);
    }

    /** ID asignado al último producto agregado con éxito. */
    public String getUltimoIdAsignado() { return ultimoIdAsignado; }

    /** Siguiente número libre de la categoría, saltando cualquier ID que ya exista. -1 si no hay. */
    private int siguienteNumero(int numCategoria) {
        if (!Categoria.esValida(numCategoria)) return -1;
        int n = contadores[numCategoria] + 1;
        while (n <= Categoria.MAX_NUMERO && indice.buscar(Categoria.formatearId(numCategoria, n)) != null) n++;
        return n > Categoria.MAX_NUMERO ? -1 : n;
    }

    /**
     * Agrega un producto. El ID NO se escribe: se asigna solo según la categoría (L001, L002... C001...).
     * Devuelve null si todo salió bien (el ID queda en getUltimoIdAsignado()), o el mensaje de error.
     */
    public String agregarProducto(String nombre, int numCategoria, double precio, int stock) {
        if (nombre == null || nombre.trim().isEmpty()) return "El nombre es obligatorio.";
        if (!Categoria.esValida(numCategoria)) return "Elija una categoría válida (1 a " + Categoria.cantidad() + ").";
        if (Double.isNaN(precio) || Double.isInfinite(precio) || precio < 0) return "El precio no es válido.";
        if (stock < 0) return "El stock no puede ser negativo.";
        String nom = nombre.trim();
        String cat = Categoria.nombre(numCategoria);
        Producto repetido = buscarNombreExacto(nom, cat);
        if (repetido != null) {
            return "Ya existe \"" + repetido.getNombre() + "\" en " + cat + " con ID " + repetido.getId()
                    + ". Use 'Reponer stock' para sumarle unidades.";
        }
        int n = siguienteNumero(numCategoria);
        if (n < 0) return "La categoría " + cat + " ya no tiene números disponibles (máximo " + Categoria.MAX_NUMERO + ").";
        Producto p = new Producto(Categoria.formatearId(numCategoria, n), nom, cat, precio, stock);
        contadores[numCategoria] = n;
        insertarProducto(p);
        ultimoIdAsignado = p.getId();
        pilaDeshacer.apilar(new Accion(Accion.AGREGAR_PRODUCTO, p, null, 0));
        pilaRehacer.vaciar();
        return null;
    }

    /** Producto con el mismo nombre (sin importar tildes/mayúsculas) dentro de una categoría, o null. */
    private Producto buscarNombreExacto(String nombre, String categoria) {
        String buscado = Categoria.normalizar(nombre);
        for (Producto q : productos.toArray(new Producto[0])) {
            if (q.getCategoria().equals(categoria) && Categoria.normalizar(q.getNombre()).equals(buscado)) return q;
        }
        return null;
    }

    /** Si el ID tiene forma letra+número de una categoría, sube el contador para que ese número no se vuelva a usar. */
    private void registrarContador(String id) {
        int[] datos = analizarId(id);
        if (datos != null && datos[1] > contadores[datos[0]]) contadores[datos[0]] = datos[1];
    }

    /** Al deshacer el último agregado de una categoría, devuelve su número para no dejar huecos. */
    private void liberarContador(String id) {
        int[] datos = analizarId(id);
        if (datos != null && datos[1] == contadores[datos[0]]) contadores[datos[0]]--;
    }

    /** {categoría, número} si el ID es del tipo L003; null si es un ID antiguo (ej. P001) u otro formato. */
    private int[] analizarId(String id) {
        if (id == null || id.length() < 2) return null;
        int cat = Categoria.numeroDePrefijo(id.charAt(0));
        if (cat < 0) return null;
        try { return new int[]{cat, Integer.parseInt(id.substring(1))}; }
        catch (NumberFormatException e) { return null; }
    }

    public String eliminarProducto(String id) {
        Producto p = buscarPorId(id);
        if (p == null) return "No existe un producto con ID " + norm(id) + ".";
        quitarProducto(p);
        pilaDeshacer.apilar(new Accion(Accion.ELIMINAR_PRODUCTO, p, null, 0));
        pilaRehacer.vaciar();
        return null;
    }

    public String reponerStock(String id, int cantidad) {
        Producto p = buscarPorId(id);
        if (p == null) return "No existe un producto con ID " + norm(id) + ".";
        if (cantidad <= 0) return "La cantidad debe ser mayor que 0.";
        p.setStock(p.getStock() + cantidad);
        pilaDeshacer.apilar(new Accion(Accion.REPONER_STOCK, p, null, cantidad));
        pilaRehacer.vaciar();
        return null;
    }

    private void insertarProducto(Producto p) {
        registrarContador(p.getId());
        productos.insertarFinal(p);
        indice.insertar(p.getId(), p);
    }

    private void quitarProducto(Producto p) {
        productos.eliminar(p);
        indice.eliminar(p.getId());
    }

    // ================= BÚSQUEDAS =================

    /** Búsqueda por ID usando el árbol AVL: O(log n). */
    public Producto buscarPorId(String id) { return indice.buscar(norm(id)); }

    /** Búsqueda binaria por ID sobre una copia ordenada con quickSort. */
    public Producto buscarPorIdBinaria(String id) {
        Producto[] arr = ordenados(POR_ID, QUICKSORT, true);
        int pos = Busqueda.binaria(arr, norm(id), p -> p.getId());
        return pos < 0 ? null : arr[pos];
    }

    /** Búsqueda secuencial por texto contenido en el nombre (sin distinguir mayúsculas ni tildes). */
    public Producto[] buscarPorNombre(String texto) {
        final String t = Categoria.normalizar(texto);
        Producto[] todos = productos.toArray(new Producto[0]);
        int n = 0;
        for (Producto p : todos) if (Categoria.normalizar(p.getNombre()).contains(t)) n++;
        Producto[] res = new Producto[n];
        int i = 0;
        for (Producto p : todos) if (Categoria.normalizar(p.getNombre()).contains(t)) res[i++] = p;
        return res;
    }

    /**
     * Filtro por categoría sobre cualquier listado (ordenado, buscado, stock bajo...).
     * numCategoria 0 (o inválido) = todas las categorías.
     */
    public Producto[] filtrarPorCategoria(Producto[] arr, int numCategoria) {
        if (!Categoria.esValida(numCategoria)) return arr;
        String nombre = Categoria.nombre(numCategoria);
        int n = 0;
        for (Producto p : arr) if (nombre.equals(p.getCategoria())) n++;
        Producto[] res = new Producto[n];
        int i = 0;
        for (Producto p : arr) if (nombre.equals(p.getCategoria())) res[i++] = p;
        return res;
    }

    public Producto[] listarPorCategoria(int numCategoria) { return filtrarPorCategoria(listar(), numCategoria); }

    // ================= CLIENTES (POR DNI) E HISTORIAL =================

    /** Búsqueda de cliente por DNI usando el árbol AVL: O(log n). */
    public ClienteRegistrado buscarClientePorDni(String dni) { return clientes.buscar(limpiarDni(dni)); }

    /** Búsqueda binaria por DNI sobre una copia ordenada (recorrido en orden del AVL). */
    public ClienteRegistrado buscarClientePorDniBinaria(String dni) {
        ClienteRegistrado[] arr = clientes.enOrden(new ClienteRegistrado[0]);
        int pos = Busqueda.binaria(arr, limpiarDni(dni), c -> c.getDni());
        return pos < 0 ? null : arr[pos];
    }

    /** Búsqueda secuencial por DNI: recorre el directorio completo, O(n). */
    public ClienteRegistrado buscarClientePorDniSecuencial(String dni) {
        final String d = limpiarDni(dni);
        ClienteRegistrado[] arr = clientes.enOrden(new ClienteRegistrado[0]);
        int pos = Busqueda.secuencial(arr, c -> c.getDni().equals(d));
        return pos < 0 ? null : arr[pos];
    }

    /** Todos los clientes registrados, ordenados por DNI. */
    public ClienteRegistrado[] listarClientes() { return clientes.enOrden(new ClienteRegistrado[0]); }

    public int cantidadClientes() { return clientes.getTamanio(); }

    /** Historial de compras del cliente: sus ventas, de la más antigua a la más reciente. */
    public Venta[] ventasDeCliente(String dni) {
        final String d = limpiarDni(dni);
        Venta[] todas = ventas.toArray(new Venta[0]);
        int n = 0;
        for (Venta v : todas) if (v.getDni().equals(d)) n++;
        Venta[] res = new Venta[n];
        int i = 0;
        for (Venta v : todas) if (v.getDni().equals(d)) res[i++] = v;
        return res;
    }

    /** Total gastado por el cliente (las boletas anuladas no cuentan). */
    public double totalGastadoPorCliente(String dni) {
        double t = 0;
        for (Venta v : ventasDeCliente(dni)) if (!v.isAnulada()) t += v.getTotal();
        return t;
    }

    /** Cantidad de compras válidas (no anuladas) del cliente. */
    public int comprasValidasDeCliente(String dni) {
        int n = 0;
        for (Venta v : ventasDeCliente(dni)) if (!v.isAnulada()) n++;
        return n;
    }

    // ================= LISTADOS Y ORDENAMIENTO =================

    public Producto[] listar() { return productos.toArray(new Producto[0]); }
    public Producto[] listarInverso() { return productos.toArrayInverso(new Producto[0]); }
    /** Recorrido en orden del AVL: productos ordenados por ID. */
    public Producto[] listarPorIdAVL() { return indice.enOrden(new Producto[0]); }
    public int cantidadProductos() { return productos.getTamanio(); }
    public int alturaArbol() { return indice.getAltura(); }

    public Producto[] ordenados(int campo, int algoritmo, boolean ascendente) {
        Producto[] copia = productos.toArray(new Producto[0]);
        final Criterio<Producto> base;
        switch (campo) {
            case POR_NOMBRE: base = (a, b) -> a.getNombre().compareToIgnoreCase(b.getNombre()); break;
            case POR_PRECIO: base = (a, b) -> Double.compare(a.getPrecio(), b.getPrecio()); break;
            case POR_STOCK:  base = (a, b) -> Integer.compare(a.getStock(), b.getStock()); break;
            default:         base = (a, b) -> a.getId().compareTo(b.getId()); break;
        }
        Criterio<Producto> criterio = ascendente ? base : (a, b) -> base.comparar(b, a);
        switch (algoritmo) {
            case BURBUJA:   Ordenamiento.burbuja(copia, criterio); break;
            case INSERCION: Ordenamiento.insercion(copia, criterio); break;
            default:        Ordenamiento.quickSort(copia, criterio); break;
        }
        return copia;
    }

    public Producto[] stockBajo(int umbral) {
        Producto[] todos = productos.toArray(new Producto[0]);
        int n = 0;
        for (Producto p : todos) if (p.getStock() <= umbral) n++;
        Producto[] res = new Producto[n];
        int i = 0;
        for (Producto p : todos) if (p.getStock() <= umbral) res[i++] = p;
        return res;
    }

    /** Valor total del inventario (precio x stock) calculado con recursividad. */
    public double valorInventario() { return sumarValor(productos.toArray(new Producto[0]), 0); }

    private double sumarValor(Producto[] a, int i) {
        if (i == a.length) return 0;                                  // caso base
        return a[i].getPrecio() * a[i].getStock() + sumarValor(a, i + 1);
    }

    // ================= FILA DE CLIENTES Y VENTAS =================

    /** Junta las líneas repetidas de un mismo producto (2 x L001 + 1 x L001 = 3 x L001). Ya validadas. */
    private ItemPedido[] unificar(ItemPedido[] items) {
        ItemPedido[] r = new ItemPedido[0];
        for (ItemPedido it : items) {
            String id = norm(it.getIdProducto());
            int pos = -1;
            for (int i = 0; i < r.length; i++) if (r[i].getIdProducto().equals(id)) pos = i;
            if (pos < 0) r = Arreglos.agregar(r, new ItemPedido(id, it.getCantidad()));
            else r[pos] = new ItemPedido(id, r[pos].getCantidad() + it.getCantidad());
        }
        return r;
    }

    /** Quita espacios y guiones al DNI escrito por el usuario ("4587 1236" -> "45871236"). */
    public static String limpiarDni(String dni) { return dni == null ? "" : dni.replaceAll("[\\s-]", ""); }

    /**
     * Registra a un cliente en la fila con un pedido de UNO O VARIOS productos.
     * El cliente se identifica por su DNI (8 dígitos). Si el DNI ya está registrado se usa su nombre y
     * apellido guardado (lo escrito en "nombre" se ignora); si es nuevo, el nombre es obligatorio y el
     * cliente queda registrado para futuras compras.
     * Devuelve null si todo salió bien, o el mensaje de error (en ese caso no se registra nada).
     */
    public String registrarCliente(String dni, String nombre, ItemPedido[] items) {
        String d = limpiarDni(dni);
        if (!ClienteRegistrado.dniValido(d)) return "El DNI debe tener exactamente 8 dígitos numéricos.";
        ClienteRegistrado reg = clientes.buscar(d);
        String nombreFinal;
        if (reg != null) {
            nombreFinal = reg.getNombre();
        } else {
            if (nombre == null || nombre.trim().isEmpty()) return "DNI nuevo: escriba el nombre y apellido del cliente.";
            nombreFinal = nombre.trim().replaceAll("\\s+", " ");
            if (nombreFinal.indexOf(' ') < 0) return "Escriba nombre y apellido del cliente.";
        }
        if (items == null || items.length == 0) return "Agregue al menos un producto al pedido.";
        for (ItemPedido it : items) {
            if (it.getCantidad() <= 0) return "La cantidad debe ser mayor que 0.";
            if (buscarPorId(it.getIdProducto()) == null) return "No existe un producto con ID " + norm(it.getIdProducto()) + ".";
        }
        ItemPedido[] unidos = unificar(items);
        for (ItemPedido it : unidos) {
            Producto p = buscarPorId(it.getIdProducto());
            if (it.getCantidad() > p.getStock()) {
                return "Stock insuficiente de " + p.getNombre() + " (" + p.getId() + "): pidió " + it.getCantidad()
                        + " y hay " + p.getStock() + ".";
            }
        }
        if (reg == null) clientes.insertar(d, new ClienteRegistrado(d, nombreFinal));
        cola.encolar(new Cliente(d, nombreFinal, unidos));
        return null;
    }

    public Cliente[] clientesEnCola() { return cola.toArray(new Cliente[0]); }

    /** "Leche Gloria 400g x2, Pollo fresco 1kg x1" con los nombres actuales de los productos. */
    public String descripcionPedido(Cliente c) {
        StringBuilder sb = new StringBuilder();
        ItemPedido[] its = c.getItems();
        for (int i = 0; i < its.length; i++) {
            Producto p = buscarPorId(its[i].getIdProducto());
            if (i > 0) sb.append(", ");
            sb.append(p == null ? its[i].getIdProducto() : p.getNombre()).append(" x").append(its[i].getCantidad());
        }
        return sb.toString();
    }

    /** Total del pedido con los precios actuales. */
    public double totalPedido(Cliente c) { return totalPedido(c.getItems()); }

    public double totalPedido(ItemPedido[] items) {
        double t = 0;
        for (ItemPedido it : items) {
            Producto p = buscarPorId(it.getIdProducto());
            if (p != null) t += p.getPrecio() * it.getCantidad();
        }
        return t;
    }

    /**
     * Atiende al cliente que está al frente de la fila y registra UNA venta (ticket) con todos sus productos.
     * Es todo o nada: si falta stock de algún producto no se vende nada y el cliente sale de la fila.
     * Devuelve un mensaje.
     */
    public String atenderSiguiente() {
        Cliente c = cola.desencolar();
        if (c == null) return "No hay clientes en la fila.";
        ItemPedido[] its = c.getItems();
        StringBuilder problemas = new StringBuilder();
        for (ItemPedido it : its) {
            Producto p = buscarPorId(it.getIdProducto());
            if (p == null) {
                problemas.append("\n - ").append(it.getIdProducto()).append(" ya no existe.");
            } else if (p.getStock() < it.getCantidad()) {
                problemas.append("\n - ").append(p.getNombre()).append(": pidió ").append(it.getCantidad())
                        .append(" y quedan ").append(p.getStock()).append(".");
            }
        }
        if (problemas.length() > 0) {
            return "No se pudo atender a " + c.getNombre() + " (no se vendió nada):" + problemas
                    + "\nSe le retira de la fila (reponga stock y regístrelo de nuevo).";
        }
        LineaVenta[] lineas = new LineaVenta[its.length];
        for (int i = 0; i < its.length; i++) {
            Producto p = buscarPorId(its[i].getIdProducto());
            p.setStock(p.getStock() - its[i].getCantidad());
            lineas[i] = new LineaVenta(p.getId(), p.getNombre(), its[i].getCantidad(), p.getPrecio());
        }
        contadorVentas++;
        Venta v = new Venta(String.format("V%03d", contadorVentas), c.getDni(), c.getNombre(), lineas, System.currentTimeMillis());
        ventas.insertarFinal(v);
        pilaDeshacer.apilar(new Accion(Accion.VENTA, null, v, 0));
        pilaRehacer.vaciar();
        StringBuilder sb = new StringBuilder(String.format("Venta %s registrada a %s (DNI %s) (%d producto(s), %d unidades):",
                v.getId(), v.getCliente(), v.getDni().isEmpty() ? "-" : v.getDni(), lineas.length, v.getCantidad()));
        for (LineaVenta l : lineas) {
            sb.append(String.format("%n - %d x %s = S/ %.2f", l.getCantidad(), l.getNombreProducto(), l.getSubtotal()));
        }
        sb.append(String.format("%nTotal: S/ %.2f", v.getTotal()));
        return sb.toString();
    }

    /**
     * Busca una venta por su número consecutivo. Acepta "1", "001", "V001", "B-001"... (se usan solo los dígitos).
     * Devuelve null si no existe.
     */
    public Venta buscarVentaPorNumero(String texto) {
        if (texto == null) return null;
        String digitos = texto.replaceAll("[^0-9]", "");
        if (digitos.isEmpty() || digitos.length() > 9) return null;
        int numero = Integer.parseInt(digitos);
        for (Venta v : ventas.toArray(new Venta[0])) if (numeroDe(v.getId()) == numero) return v;
        return null;
    }

    /** Texto de la boleta de la venta N° dado, o null si no existe esa venta. */
    public String emitirBoleta(String numero) {
        Venta v = buscarVentaPorNumero(numero);
        return v == null ? null : Boleta.texto(v);
    }

    public Venta[] listarVentas() { return ventas.toArray(new Venta[0]); }
    public int cantidadVentas() { return ventas.getTamanio(); }

    public int cantidadAnuladas() {
        int n = 0;
        for (Venta v : ventas.toArray(new Venta[0])) if (v.isAnulada()) n++;
        return n;
    }

    /**
     * Anula una boleta: devuelve al inventario las unidades de cada producto y deja la boleta en el
     * historial marcada como ANULADA (no se elimina ni se libera su número). Se puede Deshacer.
     * Devuelve null si salió bien, o el mensaje de error.
     */
    public String anularVenta(String numero) {
        Venta v = buscarVentaPorNumero(numero);
        if (v == null) return "No existe una venta con el número " + numero + ".";
        if (v.isAnulada()) return "La boleta " + v.getId() + " ya está anulada.";
        reponerLineas(v);
        v.setAnulada(true);
        pilaDeshacer.apilar(new Accion(Accion.ANULAR_VENTA, null, v, 0));
        pilaRehacer.vaciar();
        return null;
    }

    /** Suma al stock las unidades de la venta (si el producto ya no existe, se omite). */
    private void reponerLineas(Venta v) {
        for (LineaVenta l : v.getLineas()) {
            Producto q = buscarPorId(l.getIdProducto());
            if (q != null) q.setStock(q.getStock() + l.getCantidad());
        }
    }

    /** Resta del stock las unidades de la venta (al deshacer una anulación o rehacer una venta). */
    private void descontarLineas(Venta v) {
        for (LineaVenta l : v.getLineas()) {
            Producto q = buscarPorId(l.getIdProducto());
            if (q != null) q.setStock(Math.max(0, q.getStock() - l.getCantidad()));
        }
    }

    /** Total vendido: las boletas anuladas no cuentan. */
    public double totalVendido() {
        double suma = 0;
        for (Venta v : ventas.toArray(new Venta[0])) if (!v.isAnulada()) suma += v.getTotal();
        return suma;
    }

    /** Texto con el producto más vendido (por unidades, sumando todas las líneas de todas las ventas), o null. */
    public String productoMasVendido() {
        Venta[] vs = ventas.toArray(new Venta[0]);
        LineaVenta[] todas = new LineaVenta[0];
        for (Venta v : vs) if (!v.isAnulada()) for (LineaVenta l : v.getLineas()) todas = Arreglos.agregar(todas, l);
        if (todas.length == 0) return null;
        String mejorNombre = null;
        int mejor = 0;
        for (int i = 0; i < todas.length; i++) {
            int total = 0;
            for (int j = 0; j < todas.length; j++) {
                if (todas[j].getIdProducto().equals(todas[i].getIdProducto())) total += todas[j].getCantidad();
            }
            if (total > mejor) { mejor = total; mejorNombre = todas[i].getNombreProducto(); }
        }
        return mejorNombre + " (" + mejor + " unidades)";
    }

    // ================= DESHACER / REHACER =================

    public boolean puedeDeshacer() { return !pilaDeshacer.estaVacia(); }
    public boolean puedeRehacer() { return !pilaRehacer.estaVacia(); }
    public Accion[] historial() { return pilaDeshacer.toArray(new Accion[0]); }

    /** Devuelve la descripción de lo deshecho, o null si no hay nada que deshacer. */
    public String deshacer() {
        Accion a = pilaDeshacer.desapilar();
        if (a == null) return null;
        Producto p = a.getProducto();
        switch (a.getTipo()) {
            case Accion.AGREGAR_PRODUCTO:  quitarProducto(p); liberarContador(p.getId()); break;
            case Accion.ELIMINAR_PRODUCTO: insertarProducto(p); break;
            case Accion.REPONER_STOCK:     p.setStock(Math.max(0, p.getStock() - a.getCantidad())); break;
            case Accion.VENTA:
                for (LineaVenta l : a.getVenta().getLineas()) {
                    Producto q = buscarPorId(l.getIdProducto());
                    if (q != null) q.setStock(q.getStock() + l.getCantidad());
                }
                ventas.eliminar(a.getVenta());
                if (numeroDe(a.getVenta().getId()) == contadorVentas) contadorVentas--;   // el N° de boleta queda libre
                break;
            case Accion.ANULAR_VENTA:
                descontarLineas(a.getVenta());
                a.getVenta().setAnulada(false);
                break;
            default: break;
        }
        pilaRehacer.apilar(a);
        return a.toString();
    }

    /** Devuelve la descripción de lo rehecho, o null si no hay nada que rehacer. */
    public String rehacer() {
        Accion a = pilaRehacer.desapilar();
        if (a == null) return null;
        Producto p = a.getProducto();
        switch (a.getTipo()) {
            case Accion.AGREGAR_PRODUCTO:  insertarProducto(p); break;
            case Accion.ELIMINAR_PRODUCTO: quitarProducto(p); break;
            case Accion.REPONER_STOCK:     p.setStock(p.getStock() + a.getCantidad()); break;
            case Accion.VENTA:
                for (LineaVenta l : a.getVenta().getLineas()) {
                    Producto q = buscarPorId(l.getIdProducto());
                    if (q != null) q.setStock(Math.max(0, q.getStock() - l.getCantidad()));
                }
                ventas.insertarFinal(a.getVenta());
                contadorVentas = Math.max(contadorVentas, numeroDe(a.getVenta().getId()));
                break;
            case Accion.ANULAR_VENTA:
                reponerLineas(a.getVenta());
                a.getVenta().setAnulada(true);
                break;
            default: break;
        }
        pilaDeshacer.apilar(a);
        return a.toString();
    }

    // ================= PERSISTENCIA =================

    public void guardar() throws Exception {
        persistencia.guardar(productos.toArray(new Producto[0]), ventas.toArray(new Venta[0]),
                cola.toArray(new Cliente[0]), contadores, clientes.enOrden(new ClienteRegistrado[0]));
    }

    /** Carga desde el XML. Devuelve false si el archivo todavía no existe. */
    public boolean cargar() throws Exception {
        if (!persistencia.existe()) return false;
        Producto[] ps = persistencia.cargarProductos();
        Venta[] vs = persistencia.cargarVentas();
        Cliente[] cs = persistencia.cargarCola();
        int[] guardados = persistencia.cargarContadores(Categoria.cantidad());
        ClienteRegistrado[] cl = persistencia.cargarClientes();
        vaciarTodo();
        for (ClienteRegistrado c : cl) {
            if (ClienteRegistrado.dniValido(c.getDni())) clientes.insertar(c.getDni(), c);
        }
        for (Producto p : ps) {
            p.setCategoria(Categoria.canonica(p.getCategoria()));
            p.setId(norm(p.getId()));
            if (indice.buscar(p.getId()) == null) insertarProducto(p);   // ignora IDs repetidos de un XML dañado
        }
        for (int c = 1; c < contadores.length; c++) contadores[c] = Math.max(contadores[c], guardados[c]);
        for (Venta v : vs) {
            registrarSiFalta(v.getDni(), v.getCliente());   // por si el XML trae ventas de un DNI no listado
            ventas.insertarFinal(v);
            contadorVentas = Math.max(contadorVentas, numeroDe(v.getId()));
        }
        for (Cliente c : cs) { registrarSiFalta(c.getDni(), c.getNombre()); cola.encolar(c); }
        return true;
    }

    private void registrarSiFalta(String dni, String nombre) {
        if (ClienteRegistrado.dniValido(dni) && clientes.buscar(dni) == null) {
            clientes.insertar(dni, new ClienteRegistrado(dni, nombre));
        }
    }

    private int numeroDe(String idVenta) {
        try { return Integer.parseInt(idVenta.replaceAll("[^0-9]", "")); }
        catch (NumberFormatException e) { return 0; }
    }

    private void vaciarTodo() {
        productos.vaciar();
        indice.vaciar();
        clientes.vaciar();
        ventas.vaciar();
        cola.vaciar();
        pilaDeshacer.vaciar();
        pilaRehacer.vaciar();
        contadorVentas = 0;
        for (int c = 0; c < contadores.length; c++) contadores[c] = 0;
        ultimoIdAsignado = null;
    }

    /** Reemplaza todo por un conjunto de datos de ejemplo (útil para demostraciones y capturas). */
    public void cargarDatosEjemplo() {
        vaciarTodo();
        insertarProducto(new Producto("A001", "Arroz Costeño 5kg", "Abarrotes", 24.90, 40));
        insertarProducto(new Producto("A002", "Aceite Primor 1L", "Abarrotes", 9.50, 25));
        insertarProducto(new Producto("L001", "Leche Gloria 400g", "Lácteos", 4.80, 60));
        insertarProducto(new Producto("A003", "Fideos Don Vittorio", "Abarrotes", 3.20, 8));
        insertarProducto(new Producto("B001", "Gaseosa Inca Kola 1.5L", "Bebidas", 7.50, 35));
        insertarProducto(new Producto("H001", "Detergente Bolívar 1kg", "Limpieza", 11.90, 5));
        insertarProducto(new Producto("H002", "Papel Higiénico x4", "Limpieza", 6.90, 50));
        insertarProducto(new Producto("S001", "Galletas Casino", "Snacks", 1.50, 120));
        insertarProducto(new Producto("C001", "Pollo fresco 1kg", "Carnes", 12.50, 20));
        clientes.insertar("45871236", new ClienteRegistrado("45871236", "Rosa Quispe"));
        clientes.insertar("70234851", new ClienteRegistrado("70234851", "Luis Mamani"));
        clientes.insertar("41592067", new ClienteRegistrado("41592067", "Ana Condori"));
        cola.encolar(new Cliente("45871236", "Rosa Quispe", new ItemPedido[]{new ItemPedido("L001", 3), new ItemPedido("C001", 1)}));
        cola.encolar(new Cliente("70234851", "Luis Mamani", new ItemPedido[]{new ItemPedido("A001", 1), new ItemPedido("A002", 2), new ItemPedido("S001", 4)}));
        cola.encolar(new Cliente("41592067", "Ana Condori", new ItemPedido[]{new ItemPedido("B001", 2)}));
    }
}
