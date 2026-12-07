package utp.transformerds.ds;

import utp.transformerds.data.Muestra;

/** Contratos del proyecto. La aplicación usa estas firmas con ambas implementaciones. */
public interface Estructuras {
    Repositorio repositorio();
    Cola cola();
    Pila pila();
    Indice abb();
    Indice avl();
    Etiquetas etiquetas();
    Matriz matriz(int clases, boolean multi);

    interface Repositorio {
        boolean insertar(Muestra muestra);
        Muestra buscar(String id);
        boolean eliminar(String id);
        int cantidad();
        Muestra[] recorrer();

        default boolean estaVacio() {
            return cantidad() == 0;
        }
    }

    interface Cola {
        void encolar(Solicitud solicitud);
        Solicitud frente();
        Solicitud desencolar();
        int cantidad();
    }

    interface Pila {
        void apilar(Resultado resultado);
        Resultado cima();
        Resultado desapilar();
        int cantidad();
    }

    interface Indice {
        boolean insertar(Resultado resultado);
        Resultado buscar(long id);
        boolean eliminar(long id);
        Resultado[] enOrden();
        int cantidad();
        int altura();
    }

    interface Etiquetas {
        int[] codificar(String[] clases, String[] etiquetas);
    }

    interface Matriz {
        void registrar(int[] reales, int[] predichas);
        int[][] copia();
    }
}
