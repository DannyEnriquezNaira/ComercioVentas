package com.comercioventas.app.ia;

import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.servicios.ServicioTienda;

/**
 * Informes y diagnósticos de la tienda, calculados 100 % en local a partir de ServicioTienda
 * (sin conexión externa). Los usa AsistenteIA cuando el usuario pide "diagnóstico", "informe", etc.
 */
public final class Informes {
    /** Un producto con este stock o menos se considera crítico. */
    public static final int UMBRAL_CRITICO = 10;

    private final ServicioTienda tienda;

    public Informes(ServicioTienda tienda) { this.tienda = tienda; }

    // ================= INVENTARIO =================

    public String diagnosticoInventario() {
        Producto[] ps = tienda.listar();
        if (ps.length == 0) return "DIAGNÓSTICO DE INVENTARIO\nEl inventario está vacío. Cargue los datos de ejemplo (opción 12) o agregue productos.";
        int agotados = 0, criticos = 0, unidades = 0;
        for (Producto p : ps) {
            unidades += p.getStock();
            if (p.getStock() == 0) agotados++;
            else if (p.getStock() <= UMBRAL_CRITICO) criticos++;
        }
        int saludables = ps.length - agotados - criticos;
        int enRiesgo = agotados + criticos;
        double porcentaje = 100.0 * enRiesgo / ps.length;
        String estado = porcentaje < 15 ? "ESTABLE" : porcentaje < 35 ? "ATENCIÓN" : "CRÍTICO";

        StringBuilder sb = new StringBuilder("DIAGNÓSTICO DE INVENTARIO\n");
        sb.append(String.format("Estado general: %s (%.0f %% de los productos en riesgo)%n", estado, porcentaje));
        sb.append(String.format("Productos: %d | Unidades en total: %d | Valor del inventario: S/ %.2f%n", ps.length, unidades, tienda.valorInventario()));
        sb.append(String.format("Agotados: %d | Stock crítico (hasta %d u.): %d | Stock saludable: %d%n", agotados, UMBRAL_CRITICO, criticos, saludables));

        Producto[] porStock = ordenarPorStock(ps);
        if (agotados > 0) {
            sb.append("Agotados: ");
            int k = 0;
            for (Producto p : porStock) if (p.getStock() == 0) sb.append(k++ > 0 ? ", " : "").append(p.getNombre());
            sb.append('\n');
        }
        if (criticos > 0) {
            sb.append("Stock crítico (de menor a mayor):\n");
            for (Producto p : porStock) if (p.getStock() > 0 && p.getStock() <= UMBRAL_CRITICO)
                sb.append(String.format("  - %s: %d u.%n", p.getNombre(), p.getStock()));
        }
        double promedio = (double) unidades / ps.length;
        StringBuilder alto = new StringBuilder();
        int na = 0;
        for (int i = porStock.length - 1; i >= 0 && na < 3; i--)
            if (porStock[i].getStock() >= 2 * promedio && porStock[i].getStock() > UMBRAL_CRITICO) {
                alto.append(na++ > 0 ? ", " : "").append(porStock[i].getNombre()).append(" (").append(porStock[i].getStock()).append(")");
            }
        if (na > 0) sb.append("Mayor stock (posible sobreabastecimiento): ").append(alto).append('\n');
        sb.append(recomendacionCorta(porStock, agotados, criticos));
        return sb.toString().trim();
    }

    public String recomendaciones() {
        Producto[] ps = tienda.listar();
        if (ps.length == 0) return "No hay productos en el inventario.";
        Producto[] porStock = ordenarPorStock(ps);
        StringBuilder sb = new StringBuilder("PRIORIDAD DE REPOSICIÓN (de más urgente a menos)\n");
        int n = 0;
        for (Producto p : porStock) {
            if (p.getStock() > UMBRAL_CRITICO || n >= 8) break;
            n++;
            int sugerido = Math.max(20, 2 * UMBRAL_CRITICO - p.getStock());
            sb.append(String.format("%d. %s (%s): %d u. -> sugerido reponer %d u.%n", n, p.getNombre(), p.getId(), p.getStock(), sugerido));
        }
        if (n == 0) return "Por ahora ningún producto está en stock crítico (todos tienen más de " + UMBRAL_CRITICO + " unidades).";
        sb.append("Para reponer escriba, por ejemplo: \"agrega 20 unidades de ").append(primeraPalabra(porStock[0])).append("\".");
        return sb.toString().trim();
    }

    private String recomendacionCorta(Producto[] porStock, int agotados, int criticos) {
        if (agotados + criticos == 0) return "Recomendación: el inventario está sano, no hace falta reponer por ahora.";
        StringBuilder sb = new StringBuilder("Recomendación: reponer primero ");
        int n = 0;
        for (Producto p : porStock) {
            if (p.getStock() > UMBRAL_CRITICO || n >= 3) break;
            sb.append(n++ > 0 ? ", " : "").append(p.getNombre());
        }
        return sb.append(". Escriba \"qué debo reponer\" para ver el detalle.").toString();
    }

    // ================= VENTAS =================

    public String informeVentas() {
        int total = tienda.cantidadVentas();
        int anuladas = tienda.cantidadAnuladas();
        int validas = total - anuladas;
        StringBuilder sb = new StringBuilder("INFORME DE VENTAS\n");
        if (total == 0) return sb.append("Todavía no hay ventas registradas. Atienda a un cliente de la fila para generar la primera venta.").toString();
        sb.append(String.format("Ventas registradas: %d (válidas: %d, anuladas: %d)%n", total, validas, anuladas));
        sb.append(String.format("Total vendido: S/ %.2f%n", tienda.totalVendido()));
        if (validas > 0) sb.append(String.format("Ticket promedio: S/ %.2f%n", tienda.totalVendido() / validas));
        sb.append(String.format("Tasa de anulación: %.1f %%%n", 100.0 * anuladas / total));
        String top = tienda.productoMasVendido();
        sb.append("Producto más vendido: ").append(top == null ? "sin datos" : top).append('\n');
        String lectura = anuladas == 0 ? "Sin anulaciones: la operación va limpia."
                : 100.0 * anuladas / total > 20 ? "Atención: más del 20 % de las ventas se anularon; conviene revisar el motivo."
                : "Las anulaciones están en un nivel normal.";
        sb.append("Lectura: ").append(lectura);
        return sb.toString();
    }

    // ================= CLIENTES =================

    public String informeClientes() {
        ClienteRegistrado[] cs = tienda.listarClientes();
        StringBuilder sb = new StringBuilder("INFORME DE CLIENTES\n");
        if (cs.length == 0) return sb.append("No hay clientes registrados todavía.").toString();
        double[] gasto = new double[cs.length];
        int conCompras = 0;
        for (int i = 0; i < cs.length; i++) {
            gasto[i] = tienda.totalGastadoPorCliente(cs[i].getDni());
            if (tienda.comprasValidasDeCliente(cs[i].getDni()) > 0) conCompras++;
        }
        sb.append(String.format("Clientes registrados: %d | Con compras: %d | En la fila ahora: %d%n", cs.length, conCompras, tienda.clientesEnCola().length));
        // selección de los 3 que más gastaron (sin colecciones de java.util)
        boolean[] usado = new boolean[cs.length];
        sb.append("Mejores clientes por gasto:\n");
        int mostrados = 0;
        for (int r = 0; r < 3 && r < cs.length; r++) {
            int mejor = -1;
            for (int i = 0; i < cs.length; i++) if (!usado[i] && (mejor < 0 || gasto[i] > gasto[mejor])) mejor = i;
            if (mejor < 0 || gasto[mejor] <= 0) break;
            usado[mejor] = true;
            mostrados++;
            sb.append(String.format("  %d. %s (DNI %s): S/ %.2f en %d compras%n", r + 1, cs[mejor].getNombre(), cs[mejor].getDni(), gasto[mejor],
                    tienda.comprasValidasDeCliente(cs[mejor].getDni())));
        }
        if (mostrados == 0) sb.append("  (todavía ningún cliente tiene compras)\n");
        return sb.toString().trim();
    }

    // ================= GENERAL =================

    public String informeGeneral() {
        StringBuilder sb = new StringBuilder("INFORME GENERAL DE LA TIENDA\n\n");
        sb.append(diagnosticoInventario()).append("\n\n");
        sb.append(informeVentas()).append("\n\n");
        sb.append(informeClientes()).append("\n\n");
        Cliente[] fila = tienda.clientesEnCola();
        sb.append("FILA DE ATENCIÓN\n");
        sb.append(fila.length == 0 ? "No hay clientes esperando." : "Clientes esperando: " + fila.length + ". Sigue: " + fila[0].getNombre() + ".");
        return sb.toString();
    }

    public static String menu() {
        return "Puedo darle estos informes (calculados con los datos de la tienda):\n"
                + "  - \"diagnostica el stock\" (estado y riesgos del inventario)\n"
                + "  - \"qué debo reponer\" (prioridad de reposición)\n"
                + "  - \"informe de ventas\"\n"
                + "  - \"informe de clientes\"\n"
                + "  - \"informe general\" (todo lo anterior junto)";
    }

    // ================= AUXILIARES =================

    /** Copia ordenada por stock ascendente (inserción; sin java.util). */
    private static Producto[] ordenarPorStock(Producto[] origen) {
        Producto[] a = new Producto[origen.length];
        for (int i = 0; i < a.length; i++) a[i] = origen[i];
        for (int i = 1; i < a.length; i++) {
            Producto x = a[i];
            int j = i - 1;
            while (j >= 0 && a[j].getStock() > x.getStock()) { a[j + 1] = a[j]; j--; }
            a[j + 1] = x;
        }
        return a;
    }

    private static String primeraPalabra(Producto p) {
        String[] t = p.getNombre().toLowerCase().split("\\s+");
        return t.length > 0 ? t[0] : p.getNombre();
    }
}
