package com.comercioventas.app.modelo;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Acción realizada por el usuario; se guarda en las pilas de Deshacer / Rehacer. */
public class Accion {
    public static final String AGREGAR_PRODUCTO = "AGREGAR_PRODUCTO";
    public static final String ELIMINAR_PRODUCTO = "ELIMINAR_PRODUCTO";
    public static final String REPONER_STOCK = "REPONER_STOCK";
    public static final String VENTA = "VENTA";
    public static final String ANULAR_VENTA = "ANULAR_VENTA";

    private final String tipo;
    private final Producto producto;   // producto afectado (referencia al objeto del inventario)
    private final Venta venta;         // solo para VENTA
    private final int cantidad;        // unidades repuestas o vendidas
    private final long timestamp;

    public Accion(String tipo, Producto producto, Venta venta, int cantidad) {
        this.tipo = tipo;
        this.producto = producto;
        this.venta = venta;
        this.cantidad = cantidad;
        this.timestamp = System.currentTimeMillis();
    }

    public String getTipo() { return tipo; }
    public Producto getProducto() { return producto; }
    public Venta getVenta() { return venta; }
    public int getCantidad() { return cantidad; }

    @Override
    public String toString() {
        String hora = new SimpleDateFormat("HH:mm:ss").format(new Date(timestamp));
        String detalle = producto != null ? producto.getId() + " " + producto.getNombre() : "-";
        if (venta != null) detalle = venta.getId() + " (" + venta.getCliente() + ")";
        if (cantidad > 0 && venta == null) detalle += " x" + cantidad;
        return hora + " | " + tipo + " | " + detalle;
    }
}
