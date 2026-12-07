package com.comercioventas.app.estructuras.lista;

/** Nodo de la lista doblemente enlazada circular. */
public class NodoLista<T> {
    public T dato;
    public NodoLista<T> siguiente;
    public NodoLista<T> anterior;

    public NodoLista(T dato) {
        this.dato = dato;
    }
}
