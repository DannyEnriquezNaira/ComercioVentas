package com.comercioventas.app.estructuras;

/** Utilidad mínima para crear arreglos del mismo tipo que uno modelo. */
public final class Arreglos {
    private Arreglos() {}

    @SuppressWarnings("unchecked")
    public static <T> T[] crear(T[] modelo, int n) {
        return (T[]) java.lang.reflect.Array.newInstance(modelo.getClass().getComponentType(), n);
    }

    /** Copia del arreglo con un elemento más al final. */
    public static <T> T[] agregar(T[] a, T elemento) {
        T[] r = crear(a, a.length + 1);                                           // Crea un nuevo arreglo con una posición adicional.
        for (int i = 0; i < a.length; i++) r[i] = a[i];                           // Copia cada elemento en el nuevo arreglo.
        r[a.length] = elemento;                                                   // Coloca el nuevo elemento al final.
        return r;                                                                 // Devuelve el arreglo actualizado.
    }

    /** Copia del arreglo sin la posición indicada. */
    public static <T> T[] quitar(T[] a, int pos) {
        T[] r = crear(a, a.length - 1);                                          // Crea un arreglo con una posición menos.
        for (int i = 0, j = 0; i < a.length; i++) if (i != pos) r[j++] = a[i];   // Copia todos los elementos excepto el eliminado.
        return r;                                                                // Devuelve el arreglo sin el elemento seleccionado.           
    }        
}
