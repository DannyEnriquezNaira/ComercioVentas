package com.comercioventas.app.modelo;

/** Cliente que espera en la fila con el pedido de uno o varios productos. */
public class Cliente {
    private final String dni;      // vacío en datos antiguos (sin DNI)
    private final String nombre;
    private final ItemPedido[] items;

    public Cliente(String dni, String nombre, ItemPedido[] items) {
        this.dni = dni == null ? "" : dni;                                      // Asigna un DNI vacío si el valor es nulo.
        this.nombre = nombre;                                                   // Guarda el nombre del cliente.
        this.items = items;                                                     // Guarda los productos solicitados.
    }

    /** Cliente sin DNI (compatibilidad con datos antiguos). */
    public Cliente(String nombre, ItemPedido[] items) {
        this("", nombre, items);                                                // Llama al constructor principal sin DNI.
    }

    /** Pedido de un solo producto (compatibilidad con datos antiguos). */
    public Cliente(String nombre, String idProducto, int cantidad) {
        this(nombre, new ItemPedido[]{new ItemPedido(idProducto, cantidad)});
    }

    public String getDni() { return dni; }
    public String getNombre() { return nombre; }
    public ItemPedido[] getItems() { return items; }

    /** Total de unidades de todo el pedido. */
    public int cantidadTotal() {
        int t = 0;
        for (ItemPedido it : items) t += it.getCantidad();
        return t;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(nombre).append(" quiere: ");
        for (int i = 0; i < items.length; i++) sb.append(i > 0 ? ", " : "").append(items[i]);
        return sb.toString();
    }
}
