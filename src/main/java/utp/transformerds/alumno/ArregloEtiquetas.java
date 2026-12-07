package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;

/**
 * Codifica etiquetas de texto como índices enteros (arreglo 1D).
 * Costo: O(K * E), con K = clases y E = etiquetas recibidas (sin tablas hash).
 */
public final class ArregloEtiquetas implements Estructuras.Etiquetas {

    @Override
    public int[] codificar(String[] clases, String[] etiquetas) {
        int[] salida = new int[etiquetas.length];
        boolean[] usada = new boolean[clases.length]; // marca de índices ya asignados

        for (int i = 0; i < etiquetas.length; i++) {
            int indice = buscarIndice(clases, etiquetas[i]);
            if (indice < 0) {
                throw new IllegalArgumentException("Etiqueta desconocida: " + etiquetas[i]);
            }
            if (usada[indice]) {
                throw new IllegalArgumentException("Etiqueta repetida: " + etiquetas[i]);
            }
            usada[indice] = true;
            salida[i] = indice;
        }
        return salida;
    }

    /** Búsqueda lineal de una clase; devuelve -1 si no existe. */
    private static int buscarIndice(String[] clases, String etiqueta) {
        for (int k = 0; k < clases.length; k++) {
            if (clases[k].equals(etiqueta)) {
                return k;
            }
        }
        return -1;
    }
}
