package com.comercioventas.app.estructuras;

/** Criterio de comparación propio (reemplaza a java.util.Comparator). */
public interface Criterio<T> {
    int comparar(T a, T b);
}
