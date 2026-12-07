package utp.transformerds.ai;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleSupplier;

/** Pruebas numéricas y de persistencia del componente de IA provisto. */
public final class VerificarMotor {
    private VerificarMotor() {}

    public static void ejecutar() throws IOException {
        var tokens = Tokenizador.aprender(List.of("pon una alarma", "dime el tiempo", "pon música"), 64);
        for (boolean multi : new boolean[]{false, true}) {
            var encoder = new Transformer(tokens.vocabulario().size(), 8, 2, 12, new Random(3));
            var modelo = new Clasificador(tokens, encoder, new String[]{"alarma", "clima", "musica"},
                    multi, new Random(7));
            String texto = "pon una alarma";
            int[] objetivos = multi ? new int[]{0, 2} : new int[]{0};
            modelo.ajustar(modelo.codificar(texto), objetivos);
            var parametros = new ArrayList<>(encoder.parametros());
            parametros.add(modelo.cabeza.w);
            parametros.add(modelo.cabeza.b);
            comprobarGradientes(parametros, () -> modelo.perdida(modelo.predecir(texto).probabilidades(), objetivos));
            comprobarPersistencia(modelo, texto);
            System.out.println("[OK] Gradientes y checkpoint del clasificador " + (multi ? "multi" : "simple"));
        }

        var encoder = new Transformer(tokens.vocabulario().size(), 8, 2, 12, new Random(3));
        var sesgo = new Pesos(tokens.vocabulario().size());
        int[] ids = tokens.codificar("pon una alarma", encoder.longitud);
        int esperado = ids[2];
        ids[2] = Tokenizador.MASK;
        DoubleSupplier calcular = () -> Preentrenamiento.ajustar(encoder, sesgo, ids, 2, esperado);
        calcular.getAsDouble();
        var parametros = new ArrayList<>(encoder.parametros());
        parametros.add(sesgo);
        comprobarGradientes(parametros, calcular);
        System.out.println("[OK] Gradientes MLM con embeddings compartidos");
    }

    private static void comprobarGradientes(List<Pesos> parametros, DoubleSupplier perdida) {
        double[][] analiticos = parametros.stream().map(p -> p.gradiente.clone()).toArray(double[][]::new);
        for (int n = 0; n < parametros.size(); n++) {
            Pesos p = parametros.get(n);
            double[] g = analiticos[n];
            int max = 0;
            for (int i = 1; i < g.length; i++) {
                if (Math.abs(g[i]) > Math.abs(g[max])) {
                    max = i;
                }
            }
            for (int i : new int[]{max, g.length / 2}) {
                double previo = p.valor[i];
                double paso = 1e-5;
                p.valor[i] = previo + paso;
                double mas = perdida.getAsDouble();
                p.valor[i] = previo - paso;
                double menos = perdida.getAsDouble();
                p.valor[i] = previo;
                double numerico = (mas - menos) / (2 * paso);
                if (!(Math.abs(numerico - g[i]) <= 1e-5 + 1e-4 * Math.abs(g[i]))) {
                    throw new IllegalStateException("Gradiente fuera de tolerancia en tensor " + n + ", índice " + i);
                }
            }
        }
    }

    private static void comprobarPersistencia(Clasificador modelo, String texto) throws IOException {
        Path ruta = Files.createTempFile("transformerds-prueba-", ".tds");
        try {
            modelo.procedencia(new Clasificador.Procedencia("base", "train", "valid", 1, 1, 16, 0.0015, 1, 42));
            Checkpoints.guardarModelo(ruta, modelo);
            var restaurado = Checkpoints.leerModelo(ruta);
            if (!Arrays.equals(modelo.predecir(texto).probabilidades(), restaurado.predecir(texto).probabilidades())
                    || !Arrays.equals(modelo.clases(), restaurado.clases()) || modelo.multi() != restaurado.multi()) {
                throw new IllegalStateException("El checkpoint cambió las predicciones al recargar.");
            }
        } finally {
            Files.deleteIfExists(ruta);
        }
    }
}
