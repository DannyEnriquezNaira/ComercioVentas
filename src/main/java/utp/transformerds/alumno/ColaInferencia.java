package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;
import utp.transformerds.ds.Solicitud;

/**
 * Cola FIFO con nodos enlazados y referencias al frente y al final.
 * Todas las operaciones cuestan O(1).
 * Invariante: frente == null si y solo si final == null si y solo si tamano == 0.
 */
public final class ColaInferencia implements Estructuras.Cola {

    private static final class Nodo {
        final Solicitud dato;
        Nodo siguiente;

        Nodo(Solicitud dato) {
            this.dato = dato;
        }
    }

    private Nodo frente;
    private Nodo fin;
    private int tamano;

    @Override
    public void encolar(Solicitud solicitud) {
        Nodo nuevo = new Nodo(solicitud);
        if (fin == null) {
            frente = nuevo;
        } else {
            fin.siguiente = nuevo;
        }
        fin = nuevo;
        tamano++;
    }

    @Override
    public Solicitud frente() {
        return frente == null ? null : frente.dato;
    }

    @Override
    public Solicitud desencolar() {
        if (frente == null) {
            return null;
        }
        Solicitud dato = frente.dato;
        frente = frente.siguiente;
        if (frente == null) {
            fin = null; // la cola quedó vacía: se restablecen ambos extremos
        }
        tamano--;
        return dato;
    }

    @Override
    public int cantidad() {
        return tamano;
    }
}
