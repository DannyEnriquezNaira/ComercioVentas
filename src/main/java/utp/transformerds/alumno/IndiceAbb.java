package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;
import utp.transformerds.ds.Resultado;

/**
 * Árbol binario de búsqueda por Resultado.id(). Sin balanceo.
 * Costos: insertar, buscar y eliminar O(h); enOrden O(n).
 * Con IDs ascendentes h = n (el árbol degenera en lista) y el costo pasa a O(n).
 * Altura contada en nodos: vacío = 0, hoja = 1.
 */
public final class IndiceAbb implements Estructuras.Indice {

    private static final class Nodo {
        final Resultado dato;
        Nodo izq;
        Nodo der;

        Nodo(Resultado dato) {
            this.dato = dato;
        }
    }

    private Nodo raiz;
    private int tamano;
    private boolean cambio; // bandera auxiliar para insertar/eliminar recursivos

    @Override
    public boolean insertar(Resultado resultado) {
        cambio = false;
        raiz = insertar(raiz, resultado);
        return cambio;
    }

    private Nodo insertar(Nodo nodo, Resultado r) {
        if (nodo == null) {
            cambio = true;
            tamano++;
            return new Nodo(r);
        }
        if (r.id() < nodo.dato.id()) {
            nodo.izq = insertar(nodo.izq, r);
        } else if (r.id() > nodo.dato.id()) {
            nodo.der = insertar(nodo.der, r);
        } // igual: duplicado, se conserva el original
        return nodo;
    }

    @Override
    public Resultado buscar(long id) {
        Nodo actual = raiz;
        while (actual != null) {
            if (id == actual.dato.id()) {
                return actual.dato;
            }
            actual = id < actual.dato.id() ? actual.izq : actual.der;
        }
        return null;
    }

    @Override
    public boolean eliminar(long id) {
        cambio = false;
        raiz = eliminar(raiz, id);
        return cambio;
    }

    private Nodo eliminar(Nodo nodo, long id) {
        if (nodo == null) {
            return null;
        }
        if (id < nodo.dato.id()) {
            nodo.izq = eliminar(nodo.izq, id);
            return nodo;
        }
        if (id > nodo.dato.id()) {
            nodo.der = eliminar(nodo.der, id);
            return nodo;
        }
        cambio = true;
        tamano--;
        if (nodo.izq == null) {
            return nodo.der; // hoja o solo hijo derecho
        }
        if (nodo.der == null) {
            return nodo.izq; // solo hijo izquierdo
        }
        // Dos hijos: se promueve el sucesor (mínimo del subárbol derecho)
        Nodo sucesor = nodo.der;
        while (sucesor.izq != null) {
            sucesor = sucesor.izq;
        }
        Nodo reemplazo = new Nodo(sucesor.dato);
        reemplazo.izq = nodo.izq;
        reemplazo.der = quitarMinimo(nodo.der);
        return reemplazo;
    }

    private Nodo quitarMinimo(Nodo nodo) {
        if (nodo.izq == null) {
            return nodo.der;
        }
        nodo.izq = quitarMinimo(nodo.izq);
        return nodo;
    }

    @Override
    public Resultado[] enOrden() {
        Resultado[] salida = new Resultado[tamano];
        llenar(raiz, salida, new int[]{0});
        return salida;
    }

    private void llenar(Nodo nodo, Resultado[] salida, int[] posicion) {
        if (nodo == null) {
            return;
        }
        llenar(nodo.izq, salida, posicion);
        salida[posicion[0]++] = nodo.dato;
        llenar(nodo.der, salida, posicion);
    }

    @Override
    public int cantidad() {
        return tamano;
    }

    @Override
    public int altura() {
        return altura(raiz);
    }

    private int altura(Nodo nodo) {
        return nodo == null ? 0 : 1 + Math.max(altura(nodo.izq), altura(nodo.der));
    }
}
