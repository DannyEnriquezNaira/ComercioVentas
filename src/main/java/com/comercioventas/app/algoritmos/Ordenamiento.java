package com.comercioventas.app.algoritmos;

import com.comercioventas.app.estructuras.Criterio;

/** Algoritmos de ordenamiento hechos a mano. Todos ordenan el arreglo recibido (in situ). */
public final class Ordenamiento {
    private Ordenamiento() {}

    /** Burbuja: O(n^2). Se detiene si en una pasada no hubo intercambios. */
    public static <T> void burbuja(T[] a, Criterio<T> c) {
        boolean huboCambio = true;
        for (int i = 0; i < a.length - 1 && huboCambio; i++) {
            huboCambio = false;
            for (int j = 0; j < a.length - 1 - i; j++) {
                if (c.comparar(a[j], a[j + 1]) > 0) {
                    intercambiar(a, j, j + 1);
                    huboCambio = true;
                }
            }
        }
    }

    /** Inserción: O(n^2), muy buena en arreglos casi ordenados. */
    public static <T> void insercion(T[] a, Criterio<T> c) {
        for (int i = 1; i < a.length; i++) {
            T clave = a[i];
            int j = i - 1;
            while (j >= 0 && c.comparar(a[j], clave) > 0) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = clave;
        }
    }

    /** QuickSort recursivo: O(n log n) en promedio. */
    public static <T> void quickSort(T[] a, Criterio<T> c) {
        quickSort(a, 0, a.length - 1, c);
    }

    private static <T> void quickSort(T[] a, int ini, int fin, Criterio<T> c) {
        if (ini >= fin) return;                       // caso base
        int p = particion(a, ini, fin, c);
        quickSort(a, ini, p - 1, c);                  // llamadas recursivas
        quickSort(a, p + 1, fin, c);
    }

    private static <T> int particion(T[] a, int ini, int fin, Criterio<T> c) {
        int medio = ini + (fin - ini) / 2;            // pivote central (evita el peor caso en datos ordenados)
        intercambiar(a, medio, fin);
        T pivote = a[fin];
        int i = ini;
        for (int j = ini; j < fin; j++) {
            if (c.comparar(a[j], pivote) < 0) {
                intercambiar(a, i, j);
                i++;
            }
        }
        intercambiar(a, i, fin);                       // Coloca el pivote en su posición definitiva.
        return i;
    }

    private static <T> void intercambiar(T[] a, int i, int j) {
        T tmp = a[i];                                  // Guarda temporalmente el primer elemento.
        a[i] = a[j];                                   // Coloca el segundo elemento en la primera posición.
        a[j] = tmp;                                    // Coloca el elemento guardado en la segunda posición.
    }
}
