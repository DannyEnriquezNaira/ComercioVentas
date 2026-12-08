package com.comercioventas.app.estructuras.cola;

import com.comercioventas.app.estructuras.Arreglos;

/**
 * Cola FIFO enlazada hecha a mano (sin java.util.Queue).
 * Se usa para la fila de clientes: el primero en llegar a la fila es el primero en ser atendido.
 */
public class Cola<T> {
    private static class Nodo<T> {
        T dato;
        Nodo<T> siguiente;
        Nodo(T dato) { this.dato = dato; }
    }

    private Nodo<T> frente, fin;
    private int tamanio;

    public boolean estaVacia() { return frente == null; }
    public int getTamanio() { return tamanio; }

    public void encolar(T dato) {
        Nodo<T> n = new Nodo<>(dato);
        if (fin == null) { frente = n; fin = n; }
        else { fin.siguiente = n; fin = n; }
        tamanio++;
    }

    public T desencolar() {
        if (frente == null) return null;
        T d = frente.dato;
        frente = frente.siguiente;
        if (frente == null) fin = null;
        tamanio--;
        return d;
    }

    public T verFrente() { return frente == null ? null : frente.dato; }    // Consulta el primer elemento sin retirarlo.

    public void vaciar() { frente = null; fin = null; tamanio = 0; }        // Elimina todos los elementos y reinicia el tamaño.

    /** Del frente hacia el final, sin modificar la cola. */
    public T[] toArray(T[] modelo) {
        T[] arr = Arreglos.crear(modelo, tamanio);                          // Crea un arreglo del tamaño de la cola.
        Nodo<T> a = frente;                                                 // Comienza desde el primer nodo.
        int i = 0;
        while (a != null) { arr[i++] = a.dato; a = a.siguiente; }           // Copia los datos de la cola al arreglo y avanza al siguiente nodo.
        return arr;                                                         // Devuelve el arreglo obtenido.
    }
}
