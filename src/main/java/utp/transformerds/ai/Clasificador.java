package utp.transformerds.ai;

import java.util.Random;

public final class Clasificador {
    final Tokenizador tokenizador;
    final Transformer encoder;
    final Capas.Densa cabeza;
    private final String[] clases;
    private final boolean multi;
    private Procedencia procedencia;

    public record Salida(double[] probabilidades, int[] indices) {}

    public record Procedencia(String baseSha256, String trainSha256, String validSha256,
                              int epoca, int epocasSolicitadas, int lote, double tasa,
                              double cambioEncoderL2, long semilla) {}

    Clasificador(Tokenizador tokenizador, Transformer encoder, String[] clases, boolean multi, Random azar) {
        if (clases.length < 2) {
            throw new IllegalArgumentException("El clasificador requiere al menos dos clases.");
        }
        this.tokenizador = tokenizador;
        this.encoder = encoder;
        this.clases = clases.clone();
        this.multi = multi;
        cabeza = new Capas.Densa(encoder.dimension, clases.length, azar);
    }

    public String[] clases() { return clases.clone(); }
    public boolean multi() { return multi; }
    public Procedencia procedencia() { return procedencia; }
    void procedencia(Procedencia valor) { procedencia = valor; }

    int[] codificar(String texto) {
        return tokenizador.codificar(texto, encoder.longitud);
    }

    public Salida predecir(String texto) {
        var paso = encoder.aplicar(codificar(texto));
        double[] p = probabilidades(cabeza.aplicar(promedio(paso.salida())));
        return new Salida(p, seleccionar(p));
    }

    private int[] seleccionar(double[] probabilidades) {
        if (!multi) {
            int mejor = 0;
            for (int i = 1; i < probabilidades.length; i++) {
                if (probabilidades[i] > probabilidades[mejor]) {
                    mejor = i;
                }
            }
            return new int[]{mejor};
        }
        return java.util.stream.IntStream.range(0, probabilidades.length)
                .filter(i -> probabilidades[i] >= 0.5).toArray();
    }

    public double perdida(double[] probabilidades, int[] esperado) {
        if (!multi) {
            return -Math.log(Math.max(probabilidades[esperado[0]], 1e-15));
        }
        double total = 0;
        boolean[] activos = activos(esperado);
        for (int i = 0; i < probabilidades.length; i++) {
            double p = probabilidades[i];
            total -= Math.log(Math.max(activos[i] ? p : 1 - p, 1e-15));
        }
        return total / probabilidades.length;
    }

    double ajustar(int[] ids, int[] esperado) {
        var paso = encoder.aplicar(ids);
        double[][] secuencia = paso.salida();
        double[] vector = promedio(secuencia);
        double[] p = probabilidades(cabeza.aplicar(vector));
        double perdida = perdida(p, esperado);
        for (int id : esperado) {
            p[id] -= 1;
        }
        if (multi) {
            for (int i = 0; i < p.length; i++) {
                p[i] /= p.length;
            }
        }
        double[] dVector = cabeza.retropropagar(vector, p);
        double[][] dSecuencia = new double[secuencia.length][encoder.dimension];
        int inicio = secuencia.length > 1 ? 1 : 0;
        int cantidad = secuencia.length - inicio;
        for (int t = inicio; t < secuencia.length; t++) {
            for (int d = 0; d < encoder.dimension; d++) {
                dSecuencia[t][d] = dVector[d] / cantidad;
            }
        }
        encoder.retropropagar(paso, dSecuencia);
        return perdida;
    }

    private boolean[] activos(int[] esperado) {
        boolean[] activos = new boolean[clases.length];
        for (int id : esperado) {
            activos[id] = true;
        }
        return activos;
    }

    private double[] probabilidades(double[] logits) {
        if (multi) {
            for (int i = 0; i < logits.length; i++) {
                logits[i] = 1 / (1 + Math.exp(-logits[i]));
            }
        } else {
            Capas.softmax(logits);
        }
        return logits;
    }

    private double[] promedio(double[][] secuencia) {
        double[] vector = new double[encoder.dimension];
        int inicio = secuencia.length > 1 ? 1 : 0;
        int cantidad = secuencia.length - inicio;
        for (int t = inicio; t < secuencia.length; t++) {
            for (int d = 0; d < vector.length; d++) {
                vector[d] += secuencia[t][d] / cantidad;
            }
        }
        return vector;
    }
}
