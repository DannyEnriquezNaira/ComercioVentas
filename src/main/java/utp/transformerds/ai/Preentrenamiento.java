package utp.transformerds.ai;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import utp.transformerds.data.Archivos;
import utp.transformerds.data.Csv;

public final class Preentrenamiento {
    private static final int DIMENSION = 24;
    private static final int CABEZAS = 2;
    private static final int LONGITUD = 24;
    private static final int VOCABULARIO_MAXIMO = 2400;

    private Preentrenamiento() {}

    public static void ejecutar(Path corpus, Path destino, int epocas, long semilla) throws IOException {
        List<String> textos = Files.readAllLines(corpus).stream().filter(t -> !t.isBlank()).toList();
        if (textos.size() < 2) {
            throw new IllegalArgumentException("El corpus necesita dos o más líneas de texto.");
        }
        var tokenizador = Tokenizador.aprender(textos, VOCABULARIO_MAXIMO);
        var secuencias = new ArrayList<int[]>();
        for (String texto : textos) {
            int[] ids = tokenizador.codificar(texto, LONGITUD);
            if (elegirMascara(ids, null) >= 1) {
                secuencias.add(ids);
            }
        }
        if (secuencias.size() < 2) {
            throw new IllegalArgumentException("El corpus necesita al menos dos textos con tokens utilizables.");
        }

        var azar = new Random(semilla);
        var encoder = new Transformer(tokenizador.vocabulario().size(), DIMENSION, CABEZAS, LONGITUD, azar);
        var sesgoMlm = new Pesos(encoder.vocabulario);
        var parametros = new ArrayList<>(encoder.parametros());
        parametros.add(sesgoMlm);
        var optimizador = new Pesos.Adam(parametros);
        StringBuilder curva = new StringBuilder("epoca,textos,perdida_mlm\n");
        System.out.printf("Preentrenamiento MLM | %d textos | %d tokens de vocabulario%n",
                secuencias.size(), encoder.vocabulario);
        for (int epoca = 1; epoca <= epocas; epoca++) {
            Collections.shuffle(secuencias, azar);
            double suma = 0;
            int acumulados = 0;
            for (int[] secuencia : secuencias) {
                int posicion = elegirMascara(secuencia, azar);
                int[] copia = secuencia.clone();
                copia[posicion] = Tokenizador.MASK;
                suma += ajustar(encoder, sesgoMlm, copia, posicion, secuencia[posicion]);
                if (++acumulados == 32) {
                    optimizador.actualizar(acumulados, 0.0015);
                    acumulados = 0;
                }
            }
            if (acumulados > 0) {
                optimizador.actualizar(acumulados, 0.0015);
            }
            double perdida = suma / secuencias.size();
            curva.append(String.format(Locale.ROOT, "%d,%d,%.8f%n", epoca, secuencias.size(), perdida));
            System.out.printf(Locale.ROOT, "MLM %2d/%d | pérdida %.4f%n", epoca, epocas, perdida);
        }
        Checkpoints.guardarBase(destino, tokenizador, encoder, Archivos.sha256(corpus));
        Csv.guardar(destino.resolveSibling(destino.getFileName() + ".mlm.csv"), curva);
        System.out.println("Encoder base: " + destino.toAbsolutePath());
    }

    private static int elegirMascara(int[] ids, Random azar) {
        int candidatos = 0;
        int elegida = -1;
        for (int i = 1; i < ids.length; i++) {
            if (ids[i] == Tokenizador.UNK) {
                continue;
            }
            if (azar == null) {
                return i;
            }
            if (azar.nextInt(++candidatos) == 0) {
                elegida = i;
            }
        }
        return elegida;
    }

    static double ajustar(Transformer encoder, Pesos sesgoMlm, int[] ids, int posicion, int objetivo) {
        var paso = encoder.aplicar(ids);
        double[] oculto = paso.salida()[posicion];
        int ancho = encoder.dimension;
        double[] p = sesgoMlm.valor.clone();
        for (int token = 0; token < p.length; token++) {
            int inicio = token * ancho;
            for (int d = 0; d < ancho; d++) {
                p[token] += encoder.tokens.valor[inicio + d] * oculto[d];
            }
        }
        Capas.softmax(p);
        double perdida = -Math.log(Math.max(p[objetivo], 1e-15));
        p[objetivo] -= 1;
        double[][] dSalida = new double[ids.length][ancho];
        double[] dOculto = dSalida[posicion];
        for (int token = 0; token < p.length; token++) {
            int inicio = token * ancho;
            double g = p[token];
            sesgoMlm.gradiente[token] += g;
            for (int d = 0; d < ancho; d++) {
                encoder.tokens.gradiente[inicio + d] += g * oculto[d];
                dOculto[d] += g * encoder.tokens.valor[inicio + d];
            }
        }
        encoder.retropropagar(paso, dSalida);
        return perdida;
    }
}
