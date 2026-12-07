package utp.transformerds.ai;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import utp.transformerds.data.Csv;
import utp.transformerds.data.Dataset;
import utp.transformerds.data.Muestra;
import utp.transformerds.ds.Estructuras;

public final class Ajuste {
    private Ajuste() {}

    public record Config(int epocas, int lote, double tasa, long semilla, boolean multi) {
        public Config {
            if (epocas < 1 || epocas > 1000 || lote < 1 || lote > 4096
                    || !(tasa > 0 && tasa <= 0.05)) {
                throw new IllegalArgumentException("Usa 1–1000 épocas, lote 1–4096 y tasa en (0, 0.05].");
            }
        }
    }

    public static void entrenar(Path base, Path carpeta, Path salida, Config config, Estructuras ds)
            throws IOException {
        Dataset datos = new Dataset(carpeta, config.multi, ds);
        var checkpoint = Checkpoints.leerBase(base);
        var inicial = checkpoint.encoder();
        Random azar = new Random(config.semilla);
        String[] clases = datos.clases();
        var modelo = new Clasificador(inicial.tokenizador(), inicial.transformer(), clases, config.multi, azar);
        var pesosEncoder = modelo.encoder.parametros();
        double[][] baseEncoder = copia(pesosEncoder);
        var pesosModelo = new ArrayList<>(pesosEncoder);
        pesosModelo.add(modelo.cabeza.w);
        pesosModelo.add(modelo.cabeza.b);
        var optimizador = new Pesos.Adam(pesosModelo);

        Muestra[] train = datos.train().muestras();
        Muestra[] valid = datos.valid().muestras();
        var etiquetas = ds.etiquetas();
        int[][] secuencias = new int[train.length][];
        int[][] objetivos = new int[train.length][];
        int[] orden = new int[train.length];
        for (int i = 0; i < train.length; i++) {
            orden[i] = i;
            secuencias[i] = modelo.codificar(train[i].texto());
            objetivos[i] = etiquetas.codificar(clases, train[i].etiquetas());
        }
        System.out.printf(Locale.ROOT, "Ajuste fino | train %d | valid %d | clases %d | lote %d | tasa %g | semilla %d%n",
                train.length, valid.length, clases.length, config.lote, config.tasa, config.semilla);
        var referencia = Evaluacion.medir(modelo, valid, ds, null);
        StringBuilder historial = new StringBuilder("epoca,loss_train,loss_valid,exactitud_valid,macro_f1_valid\n");
        registrar(historial, 0, "", referencia);
        System.out.printf(Locale.ROOT, "Inicial, cabeza nueva | valid macro-F1 %.4f | pérdida %.4f%n",
                referencia.macroF1(), referencia.perdida());

        Evaluacion.Resumen mejor = null;
        double[][] mejorModelo = null;
        int mejorEpoca = 0;
        for (int epoca = 1; epoca <= config.epocas; epoca++) {
            mezclar(orden, azar);
            double perdida = 0;
            int acumulados = 0;
            for (int i : orden) {
                perdida += modelo.ajustar(secuencias[i], objetivos[i]);
                if (++acumulados == config.lote) {
                    optimizador.actualizar(acumulados, config.tasa);
                    acumulados = 0;
                }
            }
            if (acumulados > 0) {
                optimizador.actualizar(acumulados, config.tasa);
            }
            var actual = Evaluacion.medir(modelo, valid, ds, null);
            double perdidaTrain = perdida / train.length;
            registrar(historial, epoca, Evaluacion.numero(perdidaTrain), actual);
            System.out.printf(Locale.ROOT, "%2d/%d | train loss %.4f | valid loss %.4f | valid macro-F1 %.4f%n",
                    epoca, config.epocas, perdidaTrain, actual.perdida(), actual.macroF1());
            if (mejor == null || actual.macroF1() > mejor.macroF1()
                    || (actual.macroF1() == mejor.macroF1() && actual.perdida() < mejor.perdida())) {
                mejor = actual;
                mejorModelo = copia(pesosModelo);
                mejorEpoca = epoca;
            }
        }
        restaurar(pesosModelo, mejorModelo);
        double cambio = distancia(pesosEncoder, baseEncoder);
        modelo.procedencia(new Clasificador.Procedencia(checkpoint.sha256(), datos.train().sha256(),
                datos.valid().sha256(), mejorEpoca, config.epocas, config.lote, config.tasa, cambio, config.semilla));
        Checkpoints.guardarModelo(salida.resolve("modelo.tds"), modelo);
        Csv.guardar(salida.resolve("historial_validacion.csv"), historial);
        System.out.printf(Locale.ROOT, "Época elegida %d | cambio L2 de pesos del encoder %.6f%n", mejorEpoca, cambio);
        System.out.println("Modelo ajustado: " + salida.resolve("modelo.tds").toAbsolutePath());
    }

    public static Clasificador cargar(Path modelo) throws IOException {
        return Checkpoints.leerModelo(modelo);
    }

    private static void registrar(StringBuilder csv, int epoca, String perdida, Evaluacion.Resumen valid) {
        csv.append(Csv.fila(Integer.toString(epoca), perdida, Evaluacion.numero(valid.perdida()),
                Evaluacion.numero(valid.exactitud()), Evaluacion.numero(valid.macroF1())));
    }

    private static void mezclar(int[] valores, Random azar) {
        for (int i = valores.length - 1; i > 0; i--) {
            int j = azar.nextInt(i + 1);
            int tmp = valores[i];
            valores[i] = valores[j];
            valores[j] = tmp;
        }
    }

    private static double[][] copia(List<Pesos> pesos) {
        return pesos.stream().map(p -> p.valor.clone()).toArray(double[][]::new);
    }

    private static void restaurar(List<Pesos> pesos, double[][] copia) {
        for (int i = 0; i < pesos.size(); i++) {
            System.arraycopy(copia[i], 0, pesos.get(i).valor, 0, copia[i].length);
        }
    }

    private static double distancia(List<Pesos> pesos, double[][] copia) {
        double suma = 0;
        for (int i = 0; i < pesos.size(); i++) {
            double[] actual = pesos.get(i).valor;
            for (int j = 0; j < actual.length; j++) {
                double d = actual[j] - copia[i][j];
                suma += d * d;
            }
        }
        return Math.sqrt(suma);
    }
}
