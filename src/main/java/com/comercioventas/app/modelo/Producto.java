package com.comercioventas.app.modelo;

/** Producto del inventario de la tienda. */
public class Producto {
    private String id;
    private String nombre;
    private String categoria;
    private double precio;
    private int stock;

    public Producto() {}

    public Producto(String id, String nombre, String categoria, double precio, int stock) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.stock = stock;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    @Override
    public String toString() {
        return String.format("%-6s | %-22s | %-17s | S/ %8.2f | %5d", id, nombre, categoria, precio, stock);
    }
}
