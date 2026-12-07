package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;
import utp.transformerds.ds.Resultado;

/**
 * Pila LIFO con nodos enlazados. Todas las operaciones cuestan O(1).
 * Invariante: cima == null si y solo si tamano == 0.
 */
public final class PilaHistorial implements Estructuras.Pila {

    private static final class Nodo {
        final Resultado dato;
        final Nodo debajo;

        Nodo(Resultado dato, Nodo debajo) {
            this.dato = dato;
            this.debajo = debajo;
        }
    }

    private Nodo cima;
    private int tamano;

    @Override
    public void apilar(Resultado resultado) {
        cima = new Nodo(resultado, cima);
        tamano++;
    }

    @Override
    public Resultado cima() {
        return cima == null ? null : cima.dato;
    }

    @Override
    public Resultado desapilar() {
        if (cima == null) {
            return null;
        }
        Resultado dato = cima.dato;
        cima = cima.debajo;
        tamano--;
        return dato;
    }

    @Override
    public int cantidad() {
        return tamano;
    }
}
