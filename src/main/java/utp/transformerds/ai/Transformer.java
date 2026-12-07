package utp.transformerds.ai;

import java.util.List;
import java.util.Random;

/** Encoder bidireccional. Una capa con atención multicabeza, FFN y dos conexiones residuales. */
final class Transformer {
    final int dimension;
    final int cabezas;
    final int longitud;
    final int vocabulario;
    final Pesos tokens;
    private final Pesos posiciones;
    private final Capas.Densa q;
    private final Capas.Densa k;
    private final Capas.Densa v;
    private final Capas.Densa salidaAtencion;
    private final Capas.Densa feed1;
    private final Capas.Densa feed2;
    private final Capas.Normalizacion norma1;
    private final Capas.Normalizacion norma2;

    Transformer(int vocabulario, int dimension, int cabezas, int longitud, Random azar) {
        if (vocabulario < 4 || vocabulario > 12000 || dimension < 4 || dimension > 128
                || cabezas < 1 || dimension % cabezas != 0 || longitud < 2 || longitud > 128) {
            throw new IllegalArgumentException("Dimensiones incompatibles del encoder.");
        }
        this.vocabulario = vocabulario;
        this.dimension = dimension;
        this.cabezas = cabezas;
        this.longitud = longitud;
        tokens = new Pesos(vocabulario * dimension, azar, 0.12);
        posiciones = new Pesos(longitud * dimension, azar, 0.06);
        q = new Capas.Densa(dimension, dimension, azar);
        k = new Capas.Densa(dimension, dimension, azar);
        v = new Capas.Densa(dimension, dimension, azar);
        salidaAtencion = new Capas.Densa(dimension, dimension, azar);
        feed1 = new Capas.Densa(dimension, 2 * dimension, azar);
        feed2 = new Capas.Densa(2 * dimension, dimension, azar);
        norma1 = new Capas.Normalizacion(dimension);
        norma2 = new Capas.Normalizacion(dimension);
    }

    List<Pesos> parametros() {
        return List.of(tokens, posiciones, q.w, q.b, k.w, k.b, v.w, v.b, salidaAtencion.w,
                salidaAtencion.b, norma1.escala, norma1.sesgo, feed1.w, feed1.b,
                feed2.w, feed2.b, norma2.escala, norma2.sesgo);
    }

    record Paso(int[] ids, double[][] entrada, double[][] q, double[][] k, double[][] v,
                double[][][] atencion, double[][] contexto, Capas.Normalizacion.Paso normal1,
                double[][] activacion, Capas.Normalizacion.Paso normal2) {
        double[][] salida() {
            return normal2.salida();
        }
    }

    Paso aplicar(int[] ids) {
        int n = ids.length;
        double[][] entrada = new double[n][dimension];
        for (int t = 0; t < n; t++) {
            for (int d = 0; d < dimension; d++) {
                entrada[t][d] = tokens.valor[ids[t] * dimension + d] + posiciones.valor[t * dimension + d];
            }
        }
        double[][] Q = q.aplicar(entrada);
        double[][] K = k.aplicar(entrada);
        double[][] V = v.aplicar(entrada);
        double[][][] atencion = new double[cabezas][n][n];
        double[][] contexto = new double[n][dimension];
        int ancho = dimension / cabezas;
        double escala = 1.0 / Math.sqrt(ancho);
        for (int h = 0; h < cabezas; h++) {
            int inicio = h * ancho;
            int fin = inicio + ancho;
            for (int i = 0; i < n; i++) {
                double[] fila = atencion[h][i];
                for (int j = 0; j < n; j++) {
                    double puntaje = 0;
                    for (int d = inicio; d < fin; d++) {
                        puntaje += Q[i][d] * K[j][d];
                    }
                    fila[j] = puntaje * escala;
                }
                Capas.softmax(fila);
                for (int j = 0; j < n; j++) {
                    for (int d = inicio; d < fin; d++) {
                        contexto[i][d] += fila[j] * V[j][d];
                    }
                }
            }
        }
        var normal1 = norma1.aplicar(Capas.sumar(entrada, salidaAtencion.aplicar(contexto)));
        double[][] activacion = feed1.aplicar(normal1.salida());
        for (double[] fila : activacion) {
            for (int d = 0; d < fila.length; d++) {
                fila[d] = Math.max(0, fila[d]);
            }
        }
        var normal2 = norma2.aplicar(Capas.sumar(normal1.salida(), feed2.aplicar(activacion)));
        return new Paso(ids, entrada, Q, K, V, atencion, contexto, normal1, activacion, normal2);
    }

    void retropropagar(Paso paso, double[][] dy) {
        double[][] dResidual2 = norma2.retropropagar(paso.normal2, dy);
        double[][] dActivacion = feed2.retropropagar(paso.activacion, dResidual2);
        for (int t = 0; t < dActivacion.length; t++) {
            for (int d = 0; d < dActivacion[t].length; d++) {
                if (paso.activacion[t][d] <= 0) {
                    dActivacion[t][d] = 0;
                }
            }
        }
        double[][] dFeed = feed1.retropropagar(paso.normal1.salida(), dActivacion);
        double[][] dResidual1 = norma1.retropropagar(paso.normal1, Capas.sumar(dResidual2, dFeed));
        double[][] dContexto = salidaAtencion.retropropagar(paso.contexto, dResidual1);
        double[][] dAtencion = retropropagarAtencion(paso, dContexto);
        double[][] dEntrada = Capas.sumar(dResidual1, dAtencion);
        for (int t = 0; t < paso.ids.length; t++) {
            for (int d = 0; d < dimension; d++) {
                double gradiente = dEntrada[t][d];
                tokens.gradiente[paso.ids[t] * dimension + d] += gradiente;
                posiciones.gradiente[t * dimension + d] += gradiente;
            }
        }
    }

    private double[][] retropropagarAtencion(Paso paso, double[][] dContexto) {
        int n = paso.ids.length;
        double[][] dQ = new double[n][dimension];
        double[][] dK = new double[n][dimension];
        double[][] dV = new double[n][dimension];
        int ancho = dimension / cabezas;
        double escala = 1.0 / Math.sqrt(ancho);
        double[] dPesosAtencion = new double[n];
        for (int h = 0; h < cabezas; h++) {
            int inicio = h * ancho;
            int fin = inicio + ancho;
            for (int i = 0; i < n; i++) {
                double[] fila = paso.atencion[h][i];
                double suma = 0;
                for (int j = 0; j < n; j++) {
                    double g = 0;
                    for (int d = inicio; d < fin; d++) {
                        g += dContexto[i][d] * paso.v[j][d];
                        dV[j][d] += fila[j] * dContexto[i][d];
                    }
                    dPesosAtencion[j] = g;
                    suma += fila[j] * g;
                }
                for (int j = 0; j < n; j++) {
                    double g = escala * fila[j] * (dPesosAtencion[j] - suma);
                    for (int d = inicio; d < fin; d++) {
                        dQ[i][d] += g * paso.k[j][d];
                        dK[j][d] += g * paso.q[i][d];
                    }
                }
            }
        }
        return Capas.sumar(Capas.sumar(q.retropropagar(paso.entrada, dQ), k.retropropagar(paso.entrada, dK)),
                v.retropropagar(paso.entrada, dV));
    }
}
