package com.comercioventas.app.algoritmos;

import com.comercioventas.app.estructuras.Clave;
import com.comercioventas.app.estructuras.Filtro;

/** Algoritmos de búsqueda hechos a mano. Devuelven la posición encontrada o -1. */
public final class Busqueda {
    private Busqueda() {}

    /** Secuencial: recorre todo el arreglo, O(n). Sirve aunque no esté ordenado. */
    public static <T> int secuencial(T[] a, Filtro<T> filtro) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] != null && filtro.cumple(a[i])) return i;
        }
        return -1;
    }

    /** Binaria recursiva: O(log n). El arreglo DEBE estar ordenado por la misma clave. */
    public static <T> int binaria(T[] a, String buscado, Clave<T> clave) {
        return binaria(a, buscado, clave, 0, a.length - 1);
    }

    private static <T> int binaria(T[] a, String buscado, Clave<T> clave, int ini, int fin) {
        if (ini > fin) return -1;                                               // caso base: no existe
        int medio = ini + (fin - ini) / 2;                                      // Calcula la posición central del intervalo
        int c = buscado.compareTo(clave.de(a[medio]));                          // Compara el valor buscado con la clave del elemento central.
        if (c == 0) return medio;                                               // Si la comparación es cero, se encontró el elemento.
        if (c < 0) return binaria(a, buscado, clave, ini, medio - 1);           // Si el valor buscado es menor, continúa por la mitad izquierda.
        return binaria(a, buscado, clave, medio + 1, fin);                      // Si es mayor, continúa por la mitad derecha.
    }
}
