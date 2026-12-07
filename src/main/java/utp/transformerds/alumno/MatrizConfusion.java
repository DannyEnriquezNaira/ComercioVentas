package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;

/**
 * Matriz de confusión (arreglo 2D).
 * Modo simple: celdas[real][predicha] es un conteo.
 * Modo multi: una fila por clase con columnas {TN, FP, FN, TP}.
 * Costo de registrar: O(1) en modo simple y O(K) en modo multi.
 */
public final class MatrizConfusion implements Estructuras.Matriz {
    private static final int TN = 0;
    private static final int FP = 1;
    private static final int FN = 2;
    private static final int TP = 3;

    private final int[][] celdas;
    private final boolean multi;

    public MatrizConfusion(int clases, boolean multi) {
        this.celdas = new int[clases][multi ? 4 : clases];
        this.multi = multi;
    }

    @Override
    public void registrar(int[] reales, int[] predichas) {
        if (!multi) {
            celdas[reales[0]][predichas[0]]++;
            return;
        }
        for (int k = 0; k < celdas.length; k++) {
            boolean esReal = contiene(reales, k);
            boolean esPredicha = contiene(predichas, k);
            int columna;
            if (esReal && esPredicha) {
                columna = TP;
            } else if (esPredicha) {
                columna = FP;
            } else if (esReal) {
                columna = FN;
            } else {
                columna = TN;
            }
            celdas[k][columna]++;
        }
    }

    @Override
    public int[][] copia() {
        int[][] copia = new int[celdas.length][];
        for (int i = 0; i < celdas.length; i++) {
            copia[i] = celdas[i].clone(); // copia profunda: cada fila es nueva
        }
        return copia;
    }

    private static boolean contiene(int[] valores, int objetivo) {
        for (int v : valores) {
            if (v == objetivo) {
                return true;
            }
        }
        return false;
    }
}
