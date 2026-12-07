package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;
import utp.transformerds.ds.Resultado;

/**
 * Árbol AVL por Resultado.id(). Cada nodo guarda su altura y tras insertar o eliminar
 * se restablece |balance| <= 1 con rotaciones simples y dobles.
 * Costos: insertar, buscar y eliminar O(log n); enOrden O(n); altura O(1).
 * Altura contada en nodos: vacío = 0, hoja = 1.
 */
public final class IndiceAvl implements Estructuras.Indice {

    private static final class Nodo {
        final Resultado dato;
        Nodo izq;
        Nodo der;
        int altura = 1;

        Nodo(Resultado dato) {
            this.dato = dato;
        }
    }

    private Nodo raiz;
    private int tamano;
    private boolean cambio;

    // ---------- utilidades de altura y balance ----------

    private static int alt(Nodo n) {
        return n == null ? 0 : n.altura;
    }

    private static void actualizar(Nodo n) {
        n.altura = 1 + Math.max(alt(n.izq), alt(n.der));
    }

    private static int balance(Nodo n) {
        return alt(n.izq) - alt(n.der);
    }

    // ---------- rotaciones ----------

    private static Nodo rotarDerecha(Nodo y) {
        Nodo x = y.izq;
        y.izq = x.der;
        x.der = y;
        actualizar(y);
        actualizar(x);
        return x;
    }

    private static Nodo rotarIzquierda(Nodo x) {
        Nodo y = x.der;
        x.der = y.izq;
        y.izq = x;
        actualizar(x);
        actualizar(y);
        return y;
    }

    /** Actualiza la altura del nodo y aplica el caso LL, LR, RR o RL si hay desbalance. */
    private static Nodo balancear(Nodo n) {
        actualizar(n);
        int b = balance(n);
        if (b > 1) {
            if (balance(n.izq) < 0) {
                n.izq = rotarIzquierda(n.izq); // caso izquierda-derecha
            }
            return rotarDerecha(n);            // caso izquierda-izquierda
        }
        if (b < -1) {
            if (balance(n.der) > 0) {
                n.der = rotarDerecha(n.der);   // caso derecha-izquierda
            }
            return rotarIzquierda(n);          // caso derecha-derecha
        }
        return n;
    }

    // ---------- operaciones públicas ----------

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
        } else {
            return nodo; // duplicado: no cambia nada
        }
        return balancear(nodo);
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
        } else if (id > nodo.dato.id()) {
            nodo.der = eliminar(nodo.der, id);
        } else {
            cambio = true;
            tamano--;
            if (nodo.izq == null) {
                return nodo.der;
            }
            if (nodo.der == null) {
                return nodo.izq;
            }
            // Dos hijos: se promueve el sucesor inorden
            Nodo sucesor = nodo.der;
            while (sucesor.izq != null) {
                sucesor = sucesor.izq;
            }
            Nodo reemplazo = new Nodo(sucesor.dato);
            reemplazo.izq = nodo.izq;
            reemplazo.der = quitarMinimo(nodo.der);
            nodo = reemplazo;
        }
        return balancear(nodo);
    }

    private Nodo quitarMinimo(Nodo nodo) {
        if (nodo.izq == null) {
            return nodo.der;
        }
        nodo.izq = quitarMinimo(nodo.izq);
        return balancear(nodo);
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
        return alt(raiz);
    }
}
