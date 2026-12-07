package utp.transformerds.ai;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

final class Pesos {
    final double[] valor;
    final double[] gradiente;

    Pesos(int cantidad) {
        valor = new double[cantidad];
        gradiente = new double[cantidad];
    }

    Pesos(int cantidad, Random azar, double escala) {
        this(cantidad);
        for (int i = 0; i < cantidad; i++) {
            valor[i] = azar.nextGaussian() * escala;
        }
    }

    static final class Adam {
        private final List<Pesos> parametros;
        private final double[][] momento;
        private final double[][] varianza;
        private int paso;

        Adam(List<Pesos> parametros) {
            this.parametros = List.copyOf(parametros);
            momento = new double[parametros.size()][];
            varianza = new double[parametros.size()][];
            for (int p = 0; p < parametros.size(); p++) {
                int n = parametros.get(p).valor.length;
                momento[p] = new double[n];
                varianza[p] = new double[n];
            }
        }

        void actualizar(int ejemplos, double tasa) {
            double norma2 = 0;
            for (Pesos parametro : parametros) {
                for (double g : parametro.gradiente) {
                    double media = g / ejemplos;
                    norma2 += media * media;
                }
            }
            if (!Double.isFinite(norma2)) {
                throw new IllegalStateException("Gradiente no finito. Revisa los datos y la tasa.");
            }
            double factor = Math.min(1, 5.0 / Math.max(Math.sqrt(norma2), 1e-12)) / ejemplos;
            paso++;
            double sesgoM = 1 - Math.pow(0.9, paso);
            double sesgoV = 1 - Math.pow(0.999, paso);
            for (int p = 0; p < parametros.size(); p++) {
                Pesos pesos = parametros.get(p);
                double[] m = momento[p];
                double[] v = varianza[p];
                for (int i = 0; i < pesos.valor.length; i++) {
                    double g = pesos.gradiente[i] * factor;
                    m[i] = 0.9 * m[i] + 0.1 * g;
                    v[i] = 0.999 * v[i] + 0.001 * g * g;
                    pesos.valor[i] -= tasa * (m[i] / sesgoM) / (Math.sqrt(v[i] / sesgoV) + 1e-8);
                }
                Arrays.fill(pesos.gradiente, 0.0);
            }
        }
    }
}
