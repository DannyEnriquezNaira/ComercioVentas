package com.comercioventas.app.ui;

import com.comercioventas.app.modelo.Accion;
import com.comercioventas.app.modelo.Categoria;
import com.comercioventas.app.estructuras.Arreglos;
import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.ItemPedido;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.modelo.Venta;
import com.comercioventas.app.ia.AsistenteIA;
import com.comercioventas.app.servicios.ServicioTienda;

import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Programa principal en modo CONSOLA: simulación de una tienda (comercio / ventas).
 * Ejecutar: java -cp out com.comercioventas.app.ui.MenuConsola
 */
public class MenuConsola {
    private static final String RUTA_XML = "tienda_datos.xml";

    private final ServicioTienda servicio;
    private final boolean cargarAlInicio;
    private final Scanner in = new Scanner(System.in);

    public MenuConsola() {
        this(new ServicioTienda(RUTA_XML), true);
    }

    /** Usa un servicio ya creado (compartido con el dashboard). */
    public MenuConsola(ServicioTienda servicio, boolean cargarAlInicio) {
        this.servicio = servicio;
        this.cargarAlInicio = cargarAlInicio;
    }

    // ================= MENÚ PRINCIPAL =================

    public void iniciar() {
        System.out.println("=======================================================");
        System.out.println("  COMERCIO / VENTAS - Simulación de una tienda");
        System.out.println("=======================================================");
        if (cargarAlInicio) {
            try {
                if (servicio.cargar()) System.out.println("Datos cargados desde " + RUTA_XML);
                else System.out.println("No hay datos guardados todavía (use la opción 12 para cargar datos de ejemplo).");
            } catch (Exception e) {
                System.out.println("No se pudo leer " + RUTA_XML + ": " + e.getMessage());
            }
        }

        try {
            boolean salir = false;
            while (!salir) {
                mostrarMenu();
                int op = leerEntero("Elija una opción: ");
                System.out.println();
                switch (op) {
                    case 1:  agregarProducto(); break;
                    case 2:  buscarProducto(); break;
                    case 3:  mostrarProductos(); break;
                    case 4:  eliminarProducto(); break;
                    case 5:  reponerStock(); break;
                    case 6:  registrarCliente(); break;
                    case 7:  System.out.println(servicio.atenderSiguiente()); break;
                    case 8:  verFila(); break;
                    case 9:  verVentasYReportes(); break;
                    case 10: deshacerRehacer(); break;
                    case 11: guardarYCargar(); break;
                    case 13: emitirBoleta(); break;
                    case 14: historialCliente(); break;
                    case 15: anularBoleta(); break;
                    case 16: asistenteIA(); break;
                    case 12: servicio.cargarDatosEjemplo(); System.out.println("Datos de ejemplo cargados (9 productos y 3 clientes con DNI en la fila)."); break;
                    case 0:  salir = confirmarSalida(); break;
                    default: System.out.println("Opción no válida.");
                }
                if (!salir) pausa();
            }
        } catch (NoSuchElementException fin) {
            System.out.println("\n(Entrada finalizada)");
        }
        System.out.println("Hasta luego.");
    }

    private void mostrarMenu() {
        System.out.println();
        System.out.println("-------------------- MENÚ PRINCIPAL --------------------");
        System.out.println(" 1. Agregar producto");
        System.out.println(" 2. Búsqueda avanzada (producto o cliente por DNI)");
        System.out.println(" 3. Mostrar productos (con ordenamiento)");
        System.out.println(" 4. Eliminar producto");
        System.out.println(" 5. Reponer stock");
        System.out.println(" 6. Registrar cliente en la fila");
        System.out.println(" 7. Atender siguiente cliente (registrar venta)");
        System.out.println(" 8. Ver fila de clientes");
        System.out.println(" 9. Ver ventas y reportes");
        System.out.println("10. Deshacer / Rehacer");
        System.out.println("11. Guardar / Cargar datos (XML)");
        System.out.println("12. Cargar datos de ejemplo");
        System.out.println("13. Emitir boleta de una venta");
        System.out.println("14. Historial de compras de un cliente (por DNI)");
        System.out.println("15. Anular una boleta (repone el stock)");
        System.out.println("16. Asistente con IA (Transformer): pregunte en lenguaje natural");
        System.out.println(" 0. Salir");
        System.out.println("--------------------------------------------------------");
    }

    // ================= ASISTENTE CON IA =================

    private void asistenteIA() {
        AsistenteIA asistente;
        try {
            asistente = AsistenteIA.cargar(servicio);
        } catch (Exception e) {
            System.out.println("No se pudo iniciar el asistente de IA: " + e.getMessage());
            return;
        }
        System.out.println("--- Asistente con IA (modelo Transformer) ---");
        System.out.println("Motor: " + asistente.modo());
        System.out.println("Escriba su consulta en lenguaje natural. Escriba \"ejemplos\" para ver qué puede preguntar. ENTER vacío para volver al menú.");
        System.out.println("Ejemplos: \"cuánto cuesta la leche\" | \"qué se está agotando\" | \"agrega 20 unidades de arroz\"");
        System.out.println("          \"cuánto hemos vendido\" | \"historial del dni 45871236\" | \"quién sigue en la fila\"");
        while (true) {
            String texto = leerTexto("\nUsted > ");
            if (texto.isEmpty()) return;
            AsistenteIA.Respuesta r = asistente.consultar(texto, this::confirmar);
            if (asistente.isDepuracion() && !r.intencion().equals("-")) System.out.println(r.traza());
            System.out.println(r.mensaje());
        }
    }

    // ================= PRODUCTOS =================

    private void agregarProducto() {
        System.out.println("--- Agregar producto ---");
        String nombre = leerTexto("Nombre: ");
        if (nombre.isEmpty()) { System.out.println("Error: El nombre es obligatorio."); return; }
        mostrarCategorias();
        int cat = leerCategoria("Categoría (número): ", false);
        String idAsignado = servicio.previsualizarId(cat);
        if (idAsignado == null) {
            System.out.println("Error: la categoría " + Categoria.nombre(cat) + " ya no tiene números disponibles.");
            return;
        }
        System.out.println("ID asignado automáticamente: " + idAsignado);
        double precio = leerDecimal("Precio (S/): ");
        int stock = leerEntero("Stock inicial: ");
        String error = servicio.agregarProducto(nombre, cat, precio, stock);
        System.out.println(error == null
                ? "Producto agregado correctamente con ID " + servicio.getUltimoIdAsignado() + "."
                : "Error: " + error);
    }

    /** Lista numerada de categorías: 1 - Lácteos (L), 2 - Carnes (C)... */
    private void mostrarCategorias() {
        System.out.println("Categorías disponibles:");
        for (int i = 1; i <= Categoria.cantidad(); i++) System.out.println("  " + Categoria.etiqueta(i));
    }

    /** Pide un número de categoría. Si admiteTodas, 0 significa "todas las categorías". */
    private int leerCategoria(String msg, boolean admiteTodas) {
        while (true) {
            int n = leerEntero(msg);
            if (admiteTodas && n == 0) return 0;
            if (Categoria.esValida(n)) return n;
            System.out.println("Elija un número entre " + (admiteTodas ? "0 y " : "1 y ") + Categoria.cantidad() + ".");
        }
    }

    /** Pregunta por un filtro de categoría opcional (0 = todas). */
    private int preguntarFiltroCategoria() {
        mostrarCategorias();
        return leerCategoria("Filtrar por categoría (0 = todas): ", true);
    }

    private void mostrarListaCorta() {
        Producto[] todos = servicio.listarPorIdAVL();
        if (todos.length == 0) { System.out.println("(no hay productos registrados)"); return; }
        imprimirCabecera();
        for (Producto p : todos) System.out.println(p);
        System.out.println();
    }

    private void buscarProducto() {
        System.out.println("--- Búsqueda avanzada ---");
        System.out.println("Tipo: 1. Producto   2. DNI de cliente");
        int tipo = leerEntero("Opción: ");
        if (tipo == 2) { buscarCliente(); return; }
        if (tipo != 1) { System.out.println("Opción no válida."); return; }
        System.out.println("Método:");
        System.out.println("1. Por ID (árbol AVL)");
        System.out.println("2. Por ID (búsqueda binaria sobre arreglo ordenado)");
        System.out.println("3. Por nombre (búsqueda secuencial)");
        int modo = leerEntero("Opción: ");
        if (modo == 1 || modo == 2) {
            String id = leerTexto("ID a buscar: ");
            Producto p = (modo == 1) ? servicio.buscarPorId(id) : servicio.buscarPorIdBinaria(id);
            if (p == null) System.out.println("No se encontró el producto.");
            else { imprimirCabecera(); System.out.println(p); }
        } else if (modo == 3) {
            String texto = leerTexto("Texto del nombre: ");
            imprimirProductos(servicio.buscarPorNombre(texto));
        } else {
            System.out.println("Opción no válida.");
        }
    }

    /** Búsqueda de cliente por DNI con el método elegido; muestra su nombre e historial de compras. */
    private void buscarCliente() {
        System.out.println("Método:");
        System.out.println("1. Por DNI (árbol AVL)");
        System.out.println("2. Por DNI (búsqueda binaria sobre arreglo ordenado)");
        System.out.println("3. Por DNI (búsqueda secuencial)");
        int modo = leerEntero("Opción: ");
        if (modo < 1 || modo > 3) { System.out.println("Opción no válida."); return; }
        String dni = ServicioTienda.limpiarDni(leerTexto("DNI a buscar (8 dígitos): "));
        if (!ClienteRegistrado.dniValido(dni)) { System.out.println("El DNI debe tener exactamente 8 dígitos numéricos."); return; }
        ClienteRegistrado c = modo == 1 ? servicio.buscarClientePorDni(dni)
                : modo == 2 ? servicio.buscarClientePorDniBinaria(dni)
                : servicio.buscarClientePorDniSecuencial(dni);
        if (c == null) { System.out.println("No hay ningún cliente registrado con el DNI " + dni + "."); return; }
        imprimirHistorial(c);
    }

    private void anularBoleta() {
        System.out.println("--- Anular boleta ---");
        Venta[] ventas = servicio.listarVentas();
        if (ventas.length == 0) { System.out.println("Aún no hay ventas."); return; }
        for (Venta v : ventas) System.out.println(String.format("  N° %03d  %-14s S/ %8.2f%s",
                com.comercioventas.app.modelo.Boleta.numero(v), v.getCliente(), v.getTotal(), v.isAnulada() ? "  (ANULADA)" : ""));
        String num = leerTexto("Número de boleta a anular: ");
        Venta v = servicio.buscarVentaPorNumero(num);
        if (v == null) { System.out.println("No existe una venta con el número \"" + num + "\"."); return; }
        if (!confirmar("¿Anular la boleta " + v.getId() + " de " + v.getCliente() + "? Se repone el stock (s/n): ")) {
            System.out.println("Cancelado.");
            return;
        }
        String error = servicio.anularVenta(num);
        System.out.println(error == null ? "Boleta " + v.getId() + " anulada. Stock repuesto; sigue en el historial como ANULADA." : "Error: " + error);
    }

    private void historialCliente() {
        System.out.println("--- Historial de compras de un cliente ---");
        ClienteRegistrado[] todos = servicio.listarClientes();
        if (todos.length == 0) { System.out.println("Aún no hay clientes registrados."); return; }
        System.out.println("Clientes registrados:");
        for (ClienteRegistrado c : todos) System.out.println("  " + c.getDni() + "  " + c.getNombre());
        String dni = ServicioTienda.limpiarDni(leerTexto("DNI del cliente: "));
        if (!ClienteRegistrado.dniValido(dni)) { System.out.println("El DNI debe tener exactamente 8 dígitos numéricos."); return; }
        ClienteRegistrado c = servicio.buscarClientePorDni(dni);
        if (c == null) { System.out.println("No hay ningún cliente registrado con el DNI " + dni + "."); return; }
        imprimirHistorial(c);
    }

    private void imprimirHistorial(ClienteRegistrado c) {
        Venta[] compras = servicio.ventasDeCliente(c.getDni());
        System.out.println("Cliente: " + c.getNombre() + "   DNI: " + c.getDni());
        if (compras.length == 0) { System.out.println("Todavía no tiene compras."); return; }
        for (Venta v : compras) System.out.println(v);
        System.out.println(String.format("Compras válidas: %d   |   Total gastado (sin anuladas): S/ %.2f", servicio.comprasValidasDeCliente(c.getDni()),
                servicio.totalGastadoPorCliente(c.getDni())));
    }

    private void mostrarProductos() {
        System.out.println("--- Mostrar productos ---");
        System.out.println("1. Orden de ingreso (lista doble circular)");
        System.out.println("2. Orden inverso (recorrido hacia atrás de la lista)");
        System.out.println("3. Ordenados por ID (recorrido en orden del árbol AVL)");
        System.out.println("4. Ordenar por precio");
        System.out.println("5. Ordenar por stock");
        System.out.println("6. Ordenar por nombre");
        System.out.println("7. Productos con stock bajo");
        System.out.println("8. Filtrar por categoría");
        int op = leerEntero("Opción: ");
        switch (op) {
            case 1: imprimirProductos(servicio.listar()); break;
            case 2: imprimirProductos(servicio.listarInverso()); break;
            case 3: imprimirProductos(servicio.listarPorIdAVL()); break;
            case 4: ordenarYMostrar(ServicioTienda.POR_PRECIO); break;
            case 5: ordenarYMostrar(ServicioTienda.POR_STOCK); break;
            case 6: ordenarYMostrar(ServicioTienda.POR_NOMBRE); break;
            case 7: {
                int umbral = leerEntero("Mostrar productos con stock menor o igual a: ");
                int cat = preguntarFiltroCategoria();
                imprimirProductos(servicio.filtrarPorCategoria(servicio.stockBajo(umbral), cat));
                break;
            }
            case 8: imprimirProductos(servicio.listarPorCategoria(preguntarFiltroCategoria())); break;
            default: System.out.println("Opción no válida.");
        }
    }

    private void ordenarYMostrar(int campo) {
        System.out.println("Algoritmo: 1. Burbuja  2. Inserción  3. QuickSort");
        int alg = leerEntero("Opción: ");
        if (alg < 1 || alg > 3) { System.out.println("Opción no válida."); return; }
        System.out.println("Orden: 1. Ascendente  2. Descendente");
        boolean asc = leerEntero("Opción: ") != 2;
        int cat = preguntarFiltroCategoria();
        imprimirProductos(servicio.filtrarPorCategoria(servicio.ordenados(campo, alg, asc), cat));
    }

    private void eliminarProducto() {
        System.out.println("--- Eliminar producto ---");
        mostrarListaCorta();
        String id = leerTexto("ID del producto a eliminar: ");
        Producto p = servicio.buscarPorId(id);
        if (p == null) { System.out.println("No existe un producto con ese ID."); return; }
        System.out.println(p);
        if (!confirmar("¿Eliminar este producto? (s/n): ")) { System.out.println("Cancelado."); return; }
        String error = servicio.eliminarProducto(id);
        System.out.println(error == null ? "Producto eliminado." : "Error: " + error);
    }

    private void reponerStock() {
        System.out.println("--- Reponer stock ---");
        mostrarListaCorta();
        String id = leerTexto("ID del producto: ");
        int cant = leerEntero("Unidades a agregar: ");
        String error = servicio.reponerStock(id, cant);
        System.out.println(error == null ? "Stock actualizado." : "Error: " + error);
    }

    // ================= CLIENTES Y VENTAS =================

    private void registrarCliente() {
        System.out.println("--- Registrar cliente en la fila ---");
        String dni = ServicioTienda.limpiarDni(leerTexto("DNI del cliente (8 dígitos): "));
        if (!ClienteRegistrado.dniValido(dni)) { System.out.println("Error: El DNI debe tener exactamente 8 dígitos numéricos."); return; }
        ClienteRegistrado reg = servicio.buscarClientePorDni(dni);
        String nombre;
        if (reg != null) {
            nombre = reg.getNombre();
            System.out.println("Cliente registrado: " + nombre + " (" + servicio.comprasValidasDeCliente(dni) + " compra(s) anteriores)");
        } else {
            nombre = leerTexto("DNI nuevo. Nombre y apellido del cliente: ");
            if (nombre.isEmpty()) { System.out.println("Error: El nombre del cliente es obligatorio."); return; }
        }
        mostrarListaCorta();

        ItemPedido[] pedido = new ItemPedido[0];
        System.out.println("Agregue los productos del pedido (puede ser más de uno). ENTER vacío para terminar.");
        while (true) {
            String id = leerTexto("ID del producto" + (pedido.length == 0 ? "" : " (ENTER para terminar)") + ": ");
            if (id.isEmpty()) {
                if (pedido.length == 0) { System.out.println("Cancelado: el pedido no tiene productos."); return; }
                break;
            }
            Producto p = servicio.buscarPorId(id);
            if (p == null) { System.out.println("No existe un producto con ID " + id.toUpperCase() + "."); continue; }
            int yaPedido = cantidadEnPedido(pedido, p.getId());
            System.out.println("  " + p.getNombre() + " - S/ " + String.format("%.2f", p.getPrecio())
                    + " - stock disponible: " + p.getStock() + (yaPedido > 0 ? " (ya lleva " + yaPedido + ")" : ""));
            int cant = leerEntero("  Cantidad: ");
            if (cant <= 0) { System.out.println("  La cantidad debe ser mayor que 0."); continue; }
            if (yaPedido + cant > p.getStock()) {
                System.out.println("  No alcanza el stock: solo se pueden pedir " + (p.getStock() - yaPedido) + " más.");
                continue;
            }
            if (yaPedido == 0) {
                pedido = Arreglos.agregar(pedido, new ItemPedido(p.getId(), cant));
            } else {   // el producto ya estaba en el pedido: se juntan las cantidades en una sola línea
                for (int k = 0; k < pedido.length; k++) {
                    if (pedido[k].getIdProducto().equals(p.getId())) pedido[k] = new ItemPedido(p.getId(), yaPedido + cant);
                }
            }
            imprimirPedido(pedido);
        }
        String error = servicio.registrarCliente(dni, nombre, pedido);
        System.out.println(error == null ? "Cliente en la fila. Clientes esperando: " + servicio.clientesEnCola().length
                : "Error: " + error);
    }

    private int cantidadEnPedido(ItemPedido[] pedido, String id) {
        int t = 0;
        for (ItemPedido it : pedido) if (it.getIdProducto().equals(id)) t += it.getCantidad();
        return t;
    }

    private void imprimirPedido(ItemPedido[] pedido) {
        System.out.println("  Pedido actual:");
        for (ItemPedido it : pedido) {
            Producto p = servicio.buscarPorId(it.getIdProducto());
            System.out.println(String.format("    %d x %s (%s)", it.getCantidad(), p.getNombre(), p.getId()));
        }
        System.out.println(String.format("  Total estimado: S/ %.2f", servicio.totalPedido(pedido)));
    }

    private void verFila() {
        Cliente[] fila = servicio.clientesEnCola();
        System.out.println("--- Fila de clientes (el primero es el siguiente en ser atendido) ---");
        if (fila.length == 0) { System.out.println("La fila está vacía."); return; }
        for (int i = 0; i < fila.length; i++) {
            System.out.println(String.format("%d. %s (DNI %s) -> %s  (total S/ %.2f)", i + 1, fila[i].getNombre(),
                    fila[i].getDni().isEmpty() ? "-" : fila[i].getDni(),
                    servicio.descripcionPedido(fila[i]), servicio.totalPedido(fila[i])));
        }
    }

    private void emitirBoleta() {
        System.out.println("--- Emitir boleta ---");
        Venta[] ventas = servicio.listarVentas();
        if (ventas.length == 0) {
            System.out.println("Aún no hay ventas. Atienda a un cliente (opción 7) para generar su boleta.");
            return;
        }
        System.out.println("Boletas disponibles (una por cada cliente atendido):");
        for (Venta v : ventas) {
            System.out.println(String.format("  N° %03d  %-14s S/ %8.2f", com.comercioventas.app.modelo.Boleta.numero(v),
                    v.getCliente(), v.getTotal()));
        }
        String num = leerTexto("Número de boleta (ej. 001, 2, 010): ");
        String boleta = servicio.emitirBoleta(num);
        System.out.println();
        System.out.println(boleta == null ? "No existe una venta con el número \"" + num + "\"." : boleta);
    }

    private void verVentasYReportes() {
        Venta[] ventas = servicio.listarVentas();
        System.out.println("--- Ventas registradas ---");
        if (ventas.length == 0) System.out.println("Aún no hay ventas.");
        for (Venta v : ventas) System.out.println(v);
        System.out.println("\n--- Resumen ---");
        System.out.println("Productos registrados : " + servicio.cantidadProductos());
        System.out.println("Altura del árbol AVL  : " + servicio.alturaArbol());
        System.out.printf("Valor del inventario  : S/ %.2f (cálculo recursivo)%n", servicio.valorInventario());
        System.out.println("Ventas realizadas     : " + (servicio.cantidadVentas() - servicio.cantidadAnuladas())
                + " (boletas anuladas: " + servicio.cantidadAnuladas() + ")");
        System.out.printf("Total vendido         : S/ %.2f%n", servicio.totalVendido());
        String top = servicio.productoMasVendido();
        System.out.println("Producto más vendido  : " + (top == null ? "-" : top));
    }

    // ================= DESHACER / REHACER / ARCHIVOS =================

    private void deshacerRehacer() {
        System.out.println("--- Historial de acciones (la más reciente primero) ---");
        Accion[] h = servicio.historial();
        if (h.length == 0) System.out.println("(vacío)");
        for (Accion a : h) System.out.println("  " + a);
        System.out.println("\n1. Deshacer   2. Rehacer   0. Volver");
        int op = leerEntero("Opción: ");
        if (op == 1) {
            String r = servicio.deshacer();
            System.out.println(r == null ? "No hay acciones para deshacer." : "Deshecho: " + r);
        } else if (op == 2) {
            String r = servicio.rehacer();
            System.out.println(r == null ? "No hay acciones para rehacer." : "Rehecho: " + r);
        }
    }

    private void guardarYCargar() {
        System.out.println("1. Guardar en " + RUTA_XML + "   2. Cargar desde " + RUTA_XML);
        int op = leerEntero("Opción: ");
        try {
            if (op == 1) { servicio.guardar(); System.out.println("Datos guardados."); }
            else if (op == 2) System.out.println(servicio.cargar() ? "Datos cargados." : "El archivo todavía no existe.");
            else System.out.println("Opción no válida.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private boolean confirmarSalida() {
        if (confirmar("¿Guardar los datos antes de salir? (s/n): ")) {
            try { servicio.guardar(); System.out.println("Datos guardados."); }
            catch (Exception e) { System.out.println("No se pudo guardar: " + e.getMessage()); }
        }
        return true;
    }

    // ================= SALIDA E INGRESO =================

    private void imprimirCabecera() {
        System.out.println(String.format("%-6s | %-22s | %-17s | %11s | %5s", "ID", "Nombre", "Categoría", "Precio", "Stock"));
        System.out.println("-------+------------------------+-------------------+-------------+------");
    }

    private void imprimirProductos(Producto[] arr) {
        if (arr.length == 0) { System.out.println("No hay productos para mostrar."); return; }
        imprimirCabecera();
        for (Producto p : arr) System.out.println(p);
        System.out.println("Total: " + arr.length + " producto(s)");
    }

    private void pausa() {
        System.out.print("\nPresione ENTER para continuar...");
        in.nextLine();
    }

    private String leerTexto(String msg) {
        System.out.print(msg);
        return in.nextLine().trim();
    }

    private int leerEntero(String msg) {
        while (true) {
            String s = leerTexto(msg);
            try { return Integer.parseInt(s); }
            catch (NumberFormatException e) { System.out.println("Ingrese un número entero válido."); }
        }
    }

    private double leerDecimal(String msg) {
        while (true) {
            String s = leerTexto(msg).replace(',', '.');
            try { return Double.parseDouble(s); }
            catch (NumberFormatException e) { System.out.println("Ingrese un número válido (ej. 12.50)."); }
        }
    }

    private boolean confirmar(String msg) {
        String r = leerTexto(msg).toLowerCase();
        return r.equals("s") || r.equals("si") || r.equals("sí");
    }
}
