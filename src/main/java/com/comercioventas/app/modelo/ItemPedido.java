package com.comercioventas.app.modelo;

/** Una línea del pedido de un cliente: qué producto (por ID) y cuántas unidades. */
public class ItemPedido {
    private final String idProducto;
    private final int cantidad;

    public ItemPedido(String idProducto, int cantidad) {
        this.idProducto = idProducto;
        this.cantidad = cantidad;
    }

    public String getIdProducto() { return idProducto; }
    public int getCantidad() { return cantidad; }

    @Override
    public String toString() { return cantidad + " x " + idProducto; }
}
