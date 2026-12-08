package com.comercioventas.app.estructuras.lista;

import com.comercioventas.app.estructuras.Arreglos;
import com.comercioventas.app.estructuras.Filtro;

/**
 * Lista doblemente enlazada y circular (el último nodo apunta al primero y
 * el primero al último). Implementada a mano, sin colecciones de Java.
 * Se usa para guardar los productos y las ventas de la tienda.
 */
public class ListaDobleCircular<T> {
    private NodoLista<T> cabeza;                                                       
    private int tamanio;

    public boolean estaVacia() { return cabeza == null; }
    public int getTamanio() { return tamanio; }

    /** Inserta al final: O(1) gracias al enlace circular (cabeza.anterior es el último). */
    public void insertarFinal(T dato) {
        NodoLista<T> n = new NodoLista<>(dato);
        if (cabeza == null) {
            cabeza = n;
            n.siguiente = n;
            n.anterior = n;
        } else {
            NodoLista<T> ultimo = cabeza.anterior;
            ultimo.siguiente = n;
            n.anterior = ultimo;
            n.siguiente = cabeza;
            cabeza.anterior = n;
        }
        tamanio++;
    }

    /** Elimina el elemento indicado (comparación por referencia). */
    public boolean eliminar(T dato) {
        if (cabeza == null) return false;
        NodoLista<T> a = cabeza;
        do {
            if (a.dato == dato) {
                if (tamanio == 1) {
                    cabeza = null;
                } else {
                    a.anterior.siguiente = a.siguiente;
                    a.siguiente.anterior = a.anterior;
                    if (a == cabeza) cabeza = a.siguiente;
                }
                tamanio--;
                return true;
            }
            a = a.siguiente;
        } while (a != cabeza);
        return false;
    }

    /** Búsqueda secuencial: primer elemento que cumple el filtro. */
    public T buscar(Filtro<T> filtro) {
        if (cabeza == null) return null;
        NodoLista<T> a = cabeza;
        do {
            if (filtro.cumple(a.dato)) return a.dato;
            a = a.siguiente;
        } while (a != cabeza);
        return null;
    }

    public void vaciar() {
        cabeza = null;
        tamanio = 0;
    }

    /** Recorrido hacia adelante (orden de ingreso). */
    public T[] toArray(T[] modelo) {
        T[] arr = Arreglos.crear(modelo, tamanio);                                       // Crea un arreglo del tamaño de la lista.
        if (cabeza == null) return arr;
        NodoLista<T> a = cabeza;                                                         // Comienza desde el primer nodo.
        for (int i = 0; i < tamanio; i++) {
            arr[i] = a.dato;                                                             // Copia el dato del nodo actual al arreglo.
            a = a.siguiente;                                                             // Avanza al siguiente nodo.                                                          
        }
        return arr;                                                                      // Devuelve los elementos en orden de ingreso.
    }

    /** Recorrido hacia atrás (del último al primero): aprovecha el enlace doble. */
    public T[] toArrayInverso(T[] modelo) {
        T[] arr = Arreglos.crear(modelo, tamanio);                                       // Crea un arreglo del tamaño de la lista.
        if (cabeza == null) return arr;                                                  // Devuelve el arreglo si está vacía.
        NodoLista<T> a = cabeza.anterior;                                                // Comienza desde el último nodo.
        for (int i = 0; i < tamanio; i++) {
            arr[i] = a.dato;                                                             // Copia el dato del nodo actual al arreglo.
            a = a.anterior;                                                              // Retrocede al nodo anterior.
        }
        return arr;                                                                      // Devuelve los elementos en orden inverso.
    }
}
