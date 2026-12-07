package utp.transformerds.alumno;

import utp.transformerds.data.Muestra;
import utp.transformerds.ds.Estructuras;

/**
 * Lista enlazada simple de muestras con cabeza y cola. Conserva el orden de inserción.
 * Invariantes: IDs únicos; tamano == nodos alcanzables desde cabeza;
 * cabeza == null y cola == null cuando tamano == 0.
 * Costos (n = muestras): insertar O(n) por la verificación de ID único,
 * buscar O(n), eliminar O(n), recorrer O(n), cantidad O(1).
 */
public final class RepositorioEnlazado implements Estructuras.Repositorio {

    private static final class Nodo {
        final Muestra dato;
        Nodo siguiente;

        Nodo(Muestra dato) {
            this.dato = dato;
        }
    }

    private Nodo cabeza;
    private Nodo cola;
    private int tamano;

    @Override
    public boolean insertar(Muestra muestra) {
        if (buscar(muestra.id()) != null) {
            return false; // ID duplicado: el estado no cambia
        }
        Nodo nuevo = new Nodo(muestra);
        if (cola == null) {
            cabeza = nuevo;
        } else {
            cola.siguiente = nuevo;
        }
        cola = nuevo;
        tamano++;
        return true;
    }

    @Override
    public Muestra buscar(String id) {
        for (Nodo actual = cabeza; actual != null; actual = actual.siguiente) {
            if (actual.dato.id().equals(id)) {
                return actual.dato;
            }
        }
        return null;
    }

    @Override
    public boolean eliminar(String id) {
        Nodo anterior = null;
        Nodo actual = cabeza;
        while (actual != null && !actual.dato.id().equals(id)) {
            anterior = actual;
            actual = actual.siguiente;
        }
        if (actual == null) {
            return false; // ID ausente: el tamaño se conserva
        }
        if (anterior == null) {
            cabeza = actual.siguiente; // se elimina el primero
        } else {
            anterior.siguiente = actual.siguiente;
        }
        if (actual == cola) {
            cola = anterior; // se elimina el último (o la lista queda vacía)
        }
        tamano--;
        return true;
    }

    @Override
    public int cantidad() {
        return tamano;
    }

    @Override
    public Muestra[] recorrer() {
        Muestra[] salida = new Muestra[tamano];
        int i = 0;
        for (Nodo actual = cabeza; actual != null; actual = actual.siguiente) {
            salida[i++] = actual.dato;
        }
        return salida;
    }
}
