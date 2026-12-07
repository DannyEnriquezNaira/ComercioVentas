package com.comercioventas.app.modelo;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Venta registrada al atender a un cliente: un ticket con una o varias líneas (productos). */
public class Venta {
    private final String id;
    private final String dni;       // vacío en ventas antiguas (sin DNI)
    private final String cliente;
    private final LineaVenta[] lineas;
    private final long fecha;
    private boolean anulada;        // boleta anulada: sigue en el historial pero ya no cuenta como venta

    public Venta(String id, String dni, String cliente, LineaVenta[] lineas, long fecha) {
        this.id = id;
        this.dni = dni == null ? "" : dni;
        this.cliente = cliente;
        this.lineas = lineas;
        this.fecha = fecha;
    }

    /** Venta sin DNI (formato antiguo del XML). */
    public Venta(String id, String cliente, LineaVenta[] lineas, long fecha) {
        this(id, "", cliente, lineas, fecha);
    }

    /** Venta de un solo producto (formato antiguo del XML). */
    public Venta(String id, String cliente, String idProducto, String nombreProducto,
                 int cantidad, double precioUnitario, long fecha) {
        this(id, cliente, new LineaVenta[]{new LineaVenta(idProducto, nombreProducto, cantidad, precioUnitario)}, fecha);
    }

    public String getId() { return id; }
    public boolean isAnulada() { return anulada; }
    public void setAnulada(boolean anulada) { this.anulada = anulada; }
    public String getDni() { return dni; }
    public String getCliente() { return cliente; }
    public LineaVenta[] getLineas() { return lineas; }
    public long getFecha() { return fecha; }

    public double getTotal() {
        double t = 0;
        for (LineaVenta l : lineas) t += l.getSubtotal();
        return t;
    }

    /** Total de unidades vendidas en el ticket. */
    public int getCantidad() {
        int t = 0;
        for (LineaVenta l : lineas) t += l.getCantidad();
        return t;
    }

    /** "Leche Gloria 400g x2, Pollo fresco 1kg x1" */
    public String resumenProductos() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lineas.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(lineas[i].getNombreProducto()).append(" x").append(lineas[i].getCantidad());
        }
        return sb.toString();
    }

    public String fechaTexto() {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date(fecha));
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(String.format("%-5s | %s | %-8s | %-12s | TOTAL S/ %.2f",
                id, fechaTexto(), dni.isEmpty() ? "-" : dni, cliente, getTotal()));
        if (anulada) sb.append("  *** ANULADA ***");
        for (LineaVenta l : lineas) {
            sb.append(String.format("%n        - %-22s %3d x S/ %.2f = S/ %.2f",
                    l.getNombreProducto(), l.getCantidad(), l.getPrecioUnitario(), l.getSubtotal()));
        }
        return sb.toString();
    }
}
