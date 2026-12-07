package com.comercioventas.app.modelo;

/** Una línea de una venta: producto, cantidad y precio unitario al momento de vender. */
public class LineaVenta {
    private final String idProducto;
    private final String nombreProducto;
    private final int cantidad;
    private final double precioUnitario;

    public LineaVenta(String idProducto, String nombreProducto, int cantidad, double precioUnitario) {
        this.idProducto = idProducto;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public String getIdProducto() { return idProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public int getCantidad() { return cantidad; }
    public double getPrecioUnitario() { return precioUnitario; }
    public double getSubtotal() { return cantidad * precioUnitario; }
}
