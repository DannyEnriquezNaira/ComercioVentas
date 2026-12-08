package com.comercioventas.app.estructuras.arbol;

import com.comercioventas.app.estructuras.Arreglos;

/**
 * Árbol AVL (árbol binario de búsqueda auto-balanceado) con clave de texto.
 * Insertar, buscar y eliminar son O(log n). Se usa como índice de productos por ID.
 */
public class ArbolAVL<V> {
    private static class Nodo<V> {
        String clave;
        V valor;
        Nodo<V> izq, der;
        int altura = 1;
        Nodo(String clave, V valor) { this.clave = clave; this.valor = valor; }
    }

    private Nodo<V> raiz;
    private int tamanio;

    public int getTamanio() { return tamanio; }
    public int getAltura() { return altura(raiz); }
    public void vaciar() { raiz = null; tamanio = 0; }

    private int altura(Nodo<V> n) { return n == null ? 0 : n.altura; }
    private int factor(Nodo<V> n) { return n == null ? 0 : altura(n.izq) - altura(n.der); }
    private void actualizar(Nodo<V> n) { n.altura = 1 + Math.max(altura(n.izq), altura(n.der)); }

    private Nodo<V> rotarDerecha(Nodo<V> y) {
        Nodo<V> x = y.izq;
        y.izq = x.der;
        x.der = y;
        actualizar(y);
        actualizar(x);
        return x;
    }

    private Nodo<V> rotarIzquierda(Nodo<V> x) {
        Nodo<V> y = x.der;
        x.der = y.izq;
        y.izq = x;
        actualizar(x);
        actualizar(y);
        return y;
    }

    private Nodo<V> balancear(Nodo<V> n) {
        actualizar(n);
        int f = factor(n);
        if (f > 1) {                                   // pesado a la izquierda
            if (factor(n.izq) < 0) n.izq = rotarIzquierda(n.izq);
            return rotarDerecha(n);
        }
        if (f < -1) {                                  // pesado a la derecha
            if (factor(n.der) > 0) n.der = rotarDerecha(n.der);
            return rotarIzquierda(n);
        }
        return n;
    }

    public void insertar(String clave, V valor) { raiz = insertar(raiz, clave, valor); }

    private Nodo<V> insertar(Nodo<V> n, String clave, V valor) {
        if (n == null) { tamanio++; return new Nodo<>(clave, valor); }
        int c = clave.compareTo(n.clave);
        if (c < 0) n.izq = insertar(n.izq, clave, valor);
        else if (c > 0) n.der = insertar(n.der, clave, valor);
        else { n.valor = valor; return n; }
        return balancear(n);
    }

    public V buscar(String clave) {
        Nodo<V> a = raiz;
        while (a != null) {
            int c = clave.compareTo(a.clave);
            if (c == 0) return a.valor;
            a = c < 0 ? a.izq : a.der;
        }
        return null;
    }

    public boolean eliminar(String clave) {
        int antes = tamanio;
        raiz = eliminar(raiz, clave);
        return tamanio < antes;
    }

    private Nodo<V> eliminar(Nodo<V> n, String clave) {
        if (n == null) return null;
        int c = clave.compareTo(n.clave);
        if (c < 0) n.izq = eliminar(n.izq, clave);
        else if (c > 0) n.der = eliminar(n.der, clave);
        else {
            if (n.izq == null || n.der == null) {      // 0 o 1 hijo
                tamanio--;
                return n.izq != null ? n.izq : n.der;
            }
            Nodo<V> sucesor = n.der;                   // 2 hijos: sucesor en orden
            while (sucesor.izq != null) sucesor = sucesor.izq;
            n.clave = sucesor.clave;
            n.valor = sucesor.valor;
            n.der = eliminar(n.der, sucesor.clave);
        }
        return balancear(n);
    }

    /** Recorrido en orden (inorden): devuelve los valores ordenados por clave. */
    public V[] enOrden(V[] modelo) {
        V[] arr = Arreglos.crear(modelo, tamanio);
        llenar(raiz, arr, new int[]{0});
        return arr;
    }

    private void llenar(Nodo<V> n, V[] arr, int[] pos) {
        if (n == null) return;                         // Termina si el nodo está vacío.
        llenar(n.izq, arr, pos);                       // Recorre primero el subárbol izquierdo.
        arr[pos[0]++] = n.valor;                       // Guarda el valor y avanza a la siguiente posición.
        llenar(n.der, arr, pos);                       // Recorre después el subárbol derecho.
    }
}
