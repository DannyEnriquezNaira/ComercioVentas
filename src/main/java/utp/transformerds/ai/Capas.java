package utp.transformerds.ai;

import java.util.Arrays;
import java.util.Random;

final class Capas {
    private Capas() {}

    static void softmax(double[] vector) {
        double max = Double.NEGATIVE_INFINITY;
        for (double v : vector) {
            max = Math.max(max, v);
        }
        double total = 0;
        for (int i = 0; i < vector.length; i++) {
            vector[i] = Math.exp(vector[i] - max);
            total += vector[i];
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= total;
        }
    }

    static double[][] sumar(double[][] a, double[][] b) {
        double[][] r = new double[a.length][a[0].length];
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < a[i].length; j++) {
                r[i][j] = a[i][j] + b[i][j];
            }
        }
        return r;
    }

    static final class Densa {
        final Pesos w;
        final Pesos b;
        final int entrada;
        final int salida;

        Densa(int entrada, int salida, Random azar) {
            this.entrada = entrada;
            this.salida = salida;
            w = new Pesos(entrada * salida, azar, Math.sqrt(2.0 / (entrada + salida)));
            b = new Pesos(salida);
        }

        double[] aplicar(double[] x) {
            double[] y = new double[salida];
            for (int j = 0; j < salida; j++) {
                double total = b.valor[j];
                int inicio = j * entrada;
                for (int i = 0; i < entrada; i++) {
                    total += x[i] * w.valor[inicio + i];
                }
                y[j] = total;
            }
            return y;
        }

        double[][] aplicar(double[][] x) {
            double[][] y = new double[x.length][];
            for (int i = 0; i < x.length; i++) {
                y[i] = aplicar(x[i]);
            }
            return y;
        }

        double[] retropropagar(double[] x, double[] dy) {
            double[] dx = new double[entrada];
            for (int j = 0; j < salida; j++) {
                double g = dy[j];
                b.gradiente[j] += g;
                int inicio = j * entrada;
                for (int i = 0; i < entrada; i++) {
                    w.gradiente[inicio + i] += g * x[i];
                    dx[i] += g * w.valor[inicio + i];
                }
            }
            return dx;
        }

        double[][] retropropagar(double[][] x, double[][] dy) {
            double[][] dx = new double[x.length][];
            for (int i = 0; i < x.length; i++) {
                dx[i] = retropropagar(x[i], dy[i]);
            }
            return dx;
        }
    }

    static final class Normalizacion {
        final Pesos escala;
        final Pesos sesgo;
        private final int dimension;

        Normalizacion(int dimension) {
            this.dimension = dimension;
            escala = new Pesos(dimension);
            Arrays.fill(escala.valor, 1.0);
            sesgo = new Pesos(dimension);
        }

        record Paso(double[][] salida, double[][] centrado, double[] invDesviacion) {}

        Paso aplicar(double[][] x) {
            double[][] y = new double[x.length][dimension];
            double[][] z = new double[x.length][dimension];
            double[] inv = new double[x.length];
            for (int t = 0; t < x.length; t++) {
                double media = 0;
                for (double valor : x[t]) {
                    media += valor;
                }
                media /= dimension;
                double varianza = 0;
                for (int d = 0; d < dimension; d++) {
                    double centrado = x[t][d] - media;
                    z[t][d] = centrado;
                    varianza += centrado * centrado;
                }
                inv[t] = 1 / Math.sqrt(varianza / dimension + 1e-5);
                for (int d = 0; d < dimension; d++) {
                    z[t][d] *= inv[t];
                    y[t][d] = z[t][d] * escala.valor[d] + sesgo.valor[d];
                }
            }
            return new Paso(y, z, inv);
        }

        double[][] retropropagar(Paso paso, double[][] dy) {
            double[][] dx = new double[dy.length][dimension];
            for (int t = 0; t < dy.length; t++) {
                double suma = 0;
                double sumaProducto = 0;
                for (int d = 0; d < dimension; d++) {
                    double z = paso.centrado[t][d];
                    escala.gradiente[d] += dy[t][d] * z;
                    sesgo.gradiente[d] += dy[t][d];
                    double dz = dy[t][d] * escala.valor[d];
                    suma += dz;
                    sumaProducto += dz * z;
                }
                for (int d = 0; d < dimension; d++) {
                    double dz = dy[t][d] * escala.valor[d];
                    dx[t][d] = paso.invDesviacion[t]
                            * (dz - (suma + paso.centrado[t][d] * sumaProducto) / dimension);
                }
            }
            return dx;
        }
    }
}
