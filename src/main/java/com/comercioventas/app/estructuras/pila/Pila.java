package com.comercioventas.app.estructuras.pila;

import com.comercioventas.app.estructuras.Arreglos;

/**
 * Pila LIFO enlazada hecha a mano (sin java.util.Stack).
 * Se usa para Deshacer / Rehacer acciones.
 */
public class Pila<T> {
    private static class Nodo<T> {
        T dato;
        Nodo<T> siguiente;
        Nodo(T dato) { this.dato = dato; }
    }

    private Nodo<T> cima;
    private int tamanio;

    public boolean estaVacia() { return cima == null; }
    public int getTamanio() { return tamanio; }

    public void apilar(T dato) {
        Nodo<T> n = new Nodo<>(dato);
        n.siguiente = cima;
        cima = n;
        tamanio++;
    }

    public T desapilar() {
        if (cima == null) return null;
        T d = cima.dato;
        cima = cima.siguiente;
        tamanio--;
        return d;
    }

    public T verCima() { return cima == null ? null : cima.dato; }

    public void vaciar() { cima = null; tamanio = 0; }

    /** De la cima hacia la base (lo más reciente primero), sin modificar la pila. */
    public T[] toArray(T[] modelo) {
        T[] arr = Arreglos.crear(modelo, tamanio);
        Nodo<T> a = cima;
        int i = 0;
        while (a != null) { arr[i++] = a.dato; a = a.siguiente; }
        return arr;
    }
}
