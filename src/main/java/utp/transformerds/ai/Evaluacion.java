package utp.transformerds.ai;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import utp.transformerds.data.Csv;
import utp.transformerds.data.Dataset;
import utp.transformerds.data.Muestra;
import utp.transformerds.ds.Estructuras;

public final class Evaluacion {
    private Evaluacion() {}

    record Resumen(int n, double exactitud, double macroF1, double perdida, int[][] matriz,
                   int[] soporte, double[] precision, double[] recall, double[] f1) {}

    public static void ejecutar(Clasificador modelo, Path carpeta, Path salida, Estructuras ds) throws IOException {
        var datos = new Dataset(carpeta, modelo.multi(), ds);
        var origen = modelo.procedencia();
        if (!Arrays.equals(modelo.clases(), datos.clases())
                || !origen.trainSha256().equals(datos.train().sha256())
                || !origen.validSha256().equals(datos.valid().sha256())) {
            throw new IllegalArgumentException("Train y valid deben ser los mismos con los que se entrenó el modelo.");
        }
        String[] clases = modelo.clases();
        String[] encabezado = new String[clases.length + 3];
        encabezado[0] = "id";
        encabezado[1] = "etiqueta_real";
        encabezado[2] = "etiqueta_predicha";
        for (int k = 0; k < clases.length; k++) {
            encabezado[k + 3] = "score_" + clases[k];
        }
        var predicciones = new StringBuilder(Csv.fila(encabezado));
        var test = datos.cargarTest();
        var resumen = medir(modelo, test.muestras(), ds, predicciones);
        Csv.guardar(salida.resolve("predicciones.csv"), predicciones);
        Csv.guardar(salida.resolve("confusion_matrix.csv"), tabla(resumen, clases, modelo.multi()));
        Csv.guardar(salida.resolve("metrics.json"), json(resumen, clases, modelo, test.sha256()));
        System.out.printf(Locale.ROOT, "TEST | %d casos | exactitud %.2f%% | macro-F1 %.4f | pérdida %.4f%n",
                resumen.n, 100 * resumen.exactitud, resumen.macroF1, resumen.perdida);
        System.out.println("Evaluación: " + salida.toAbsolutePath());
    }

    static Resumen medir(Clasificador modelo, Muestra[] muestras, Estructuras ds, StringBuilder csv) {
        String[] clases = modelo.clases();
        boolean multi = modelo.multi();
        var matriz = ds.matriz(clases.length, multi);
        var etiquetas = ds.etiquetas();
        double perdida = 0;
        int aciertos = 0;
        for (Muestra muestra : muestras) {
            String[] reales = muestra.etiquetas();
            int[] esperado = etiquetas.codificar(clases, reales);
            var pred = modelo.predecir(muestra.texto());
            int[] predichas = pred.indices();
            perdida += modelo.perdida(pred.probabilidades(), esperado);
            if (Arrays.equals(esperado, predichas)) {
                aciertos++;
            }
            matriz.registrar(esperado, predichas);
            if (csv != null) {
                String[] fila = new String[clases.length + 3];
                fila[0] = muestra.id();
                fila[1] = String.join("|", reales);
                fila[2] = String.join("|", nombres(clases, predichas));
                for (int k = 0; k < clases.length; k++) {
                    fila[k + 3] = numero(pred.probabilidades()[k]);
                }
                csv.append(Csv.fila(fila));
            }
        }
        return resumir(muestras.length, aciertos, perdida, matriz.copia(), multi);
    }

    public static String[] nombres(String[] clases, int[] indices) {
        String[] nombres = new String[indices.length];
        for (int i = 0; i < indices.length; i++) {
            nombres[i] = clases[indices[i]];
        }
        return nombres;
    }

    private static Resumen resumir(int n, int aciertos, double perdida, int[][] celdas, boolean multi) {
        int k = celdas.length;
        double[] precision = new double[k];
        double[] recall = new double[k];
        double[] f1 = new double[k];
        int[] soporte = new int[k];
        double macroF1 = 0;
        for (int i = 0; i < k; i++) {
            int tp;
            int fp;
            int fn;
            if (multi) {
                tp = celdas[i][3];
                fp = celdas[i][1];
                fn = celdas[i][2];
            } else {
                tp = celdas[i][i];
                fp = 0;
                fn = 0;
                for (int j = 0; j < k; j++) {
                    if (j != i) {
                        fp += celdas[j][i];
                        fn += celdas[i][j];
                    }
                }
            }
            soporte[i] = tp + fn;
            precision[i] = cociente(tp, tp + fp);
            recall[i] = cociente(tp, tp + fn);
            f1[i] = cociente(2.0 * tp, 2.0 * tp + fp + fn);
            macroF1 += f1[i];
        }
        return new Resumen(n, (double) aciertos / n, macroF1 / k, perdida / n, celdas,
                soporte, precision, recall, f1);
    }

    private static double cociente(double a, double b) {
        return b == 0 ? 0 : a / b;
    }

    private static String tabla(Resumen r, String[] clases, boolean multi) {
        String[] titulos = multi ? new String[]{"clase", "TN", "FP", "FN", "TP"}
                : new String[clases.length + 1];
        if (!multi) {
            titulos[0] = "real_vs_predicha";
            System.arraycopy(clases, 0, titulos, 1, clases.length);
        }
        var csv = new StringBuilder(Csv.fila(titulos));
        for (int i = 0; i < clases.length; i++) {
            String[] fila = new String[titulos.length];
            fila[0] = clases[i];
            for (int j = 0; j < r.matriz[i].length; j++) {
                fila[j + 1] = Integer.toString(r.matriz[i][j]);
            }
            csv.append(Csv.fila(fila));
        }
        return csv.toString();
    }

    private static String json(Resumen r, String[] clases, Clasificador modelo, String shaTest) {
        var origen = modelo.procedencia();
        var b = new StringBuilder("{\n");
        b.append("  \"particion\": \"test\",\n")
                .append("  \"modo\": ").append(modelo.multi() ? "\"multi\"" : "\"simple\"").append(",\n")
                .append("  \"n\": ").append(r.n).append(",\n")
                .append("  \"exactitud\": ").append(numero(r.exactitud)).append(",\n")
                .append("  \"macro_f1\": ").append(numero(r.macroF1)).append(",\n")
                .append("  \"perdida\": ").append(numero(r.perdida)).append(",\n")
                .append("  \"epoca_seleccionada\": ").append(origen.epoca()).append(",\n")
                .append("  \"epocas_solicitadas\": ").append(origen.epocasSolicitadas()).append(",\n")
                .append("  \"lote\": ").append(origen.lote()).append(",\n")
                .append("  \"tasa\": ").append(origen.tasa()).append(",\n")
                .append("  \"semilla\": ").append(origen.semilla()).append(",\n")
                .append("  \"cambio_encoder_l2\": ").append(numero(origen.cambioEncoderL2())).append(",\n")
                .append("  \"sha256_base\": ").append(cadena(origen.baseSha256())).append(",\n")
                .append("  \"sha256_train\": ").append(cadena(origen.trainSha256())).append(",\n")
                .append("  \"sha256_valid\": ").append(cadena(origen.validSha256())).append(",\n")
                .append("  \"sha256_test\": ").append(cadena(shaTest)).append(",\n")
                .append("  \"por_clase\": [\n");
        for (int i = 0; i < clases.length; i++) {
            if (i > 0) {
                b.append(",\n");
            }
            b.append("    {\"etiqueta\": ").append(cadena(clases[i]))
                    .append(", \"soporte\": ").append(r.soporte[i])
                    .append(", \"precision\": ").append(numero(r.precision[i]))
                    .append(", \"recall\": ").append(numero(r.recall[i]))
                    .append(", \"f1\": ").append(numero(r.f1[i])).append("}");
        }
        return b.append("\n  ]\n}\n").toString();
    }

    private static String cadena(String valor) {
        StringBuilder salida = new StringBuilder("\"");
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c == '"' || c == '\\') {
                salida.append('\\').append(c);
            } else if (c < 32) {
                salida.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
            } else {
                salida.append(c);
            }
        }
        return salida.append('"').toString();
    }

    static String numero(double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalStateException("Métrica no finita.");
        }
        return String.format(Locale.ROOT, "%.8f", valor);
    }
}
