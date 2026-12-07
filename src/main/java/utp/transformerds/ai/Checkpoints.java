package utp.transformerds.ai;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import utp.transformerds.data.Archivos;

final class Checkpoints {
    private static final int MAGIC = 0x5444534A; // TDSJ
    private static final int VERSION = 1;
    private static final int BASE = 1;
    private static final int AJUSTADO = 2;

    record Encoder(Tokenizador tokenizador, Transformer transformer) {}
    record Base(Encoder encoder, String sha256) {}

    private Checkpoints() {}

    static void guardarBase(Path ruta, Tokenizador tokenizador, Transformer encoder, String corpusSha)
            throws IOException {
        Archivos.guardar(ruta, flujo -> {
            try (var salida = new DataOutputStream(new BufferedOutputStream(flujo))) {
                cabecera(salida, BASE);
                salida.writeUTF(corpusSha);
                guardarEncoder(salida, tokenizador, encoder);
            }
        });
    }

    static Base leerBase(Path ruta) throws IOException {
        var digest = Archivos.digestSha256();
        try (var flujo = new DigestInputStream(Files.newInputStream(ruta), digest);
             var entrada = new DataInputStream(new BufferedInputStream(flujo))) {
            leerCabecera(entrada, BASE);
            entrada.readUTF(); // Huella del corpus de preentrenamiento.
            Encoder base = leerEncoder(entrada);
            fin(entrada);
            return new Base(base, Archivos.hexadecimal(digest));
        }
    }

    static void guardarModelo(Path ruta, Clasificador modelo) throws IOException {
        Archivos.guardar(ruta, flujo -> {
            try (var salida = new DataOutputStream(new BufferedOutputStream(flujo))) {
                cabecera(salida, AJUSTADO);
                var datos = modelo.procedencia();
                salida.writeUTF(datos.baseSha256());
                salida.writeUTF(datos.trainSha256());
                salida.writeUTF(datos.validSha256());
                salida.writeInt(datos.epoca());
                salida.writeInt(datos.epocasSolicitadas());
                salida.writeInt(datos.lote());
                salida.writeDouble(datos.tasa());
                salida.writeDouble(datos.cambioEncoderL2());
                salida.writeLong(datos.semilla());
                guardarEncoder(salida, modelo.tokenizador, modelo.encoder);
                salida.writeBoolean(modelo.multi());
                String[] clases = modelo.clases();
                salida.writeInt(clases.length);
                for (String clase : clases) {
                    salida.writeUTF(clase);
                }
                guardarPesos(salida, List.of(modelo.cabeza.w, modelo.cabeza.b));
            }
        });
    }

    static Clasificador leerModelo(Path ruta) throws IOException {
        try (var entrada = new DataInputStream(new BufferedInputStream(Files.newInputStream(ruta)))) {
            leerCabecera(entrada, AJUSTADO);
            var procedencia = new Clasificador.Procedencia(entrada.readUTF(), entrada.readUTF(), entrada.readUTF(),
                    entrada.readInt(), entrada.readInt(), entrada.readInt(), entrada.readDouble(),
                    entrada.readDouble(), entrada.readLong());
            Encoder base = leerEncoder(entrada);
            boolean multi = entrada.readBoolean();
            int n = entrada.readInt();
            if (n < 2 || n > 2048) {
                throw new IOException("Número de clases inválido en el checkpoint.");
            }
            String[] clases = new String[n];
            var distintos = new HashSet<String>();
            for (int i = 0; i < n; i++) {
                clases[i] = entrada.readUTF();
                if (clases[i].isBlank() || !distintos.add(clases[i])) {
                    throw new IOException("Clases inválidas en el checkpoint.");
                }
            }
            Clasificador modelo = new Clasificador(base.tokenizador, base.transformer, clases, multi, new Random(0));
            leerPesos(entrada, List.of(modelo.cabeza.w, modelo.cabeza.b));
            modelo.procedencia(procedencia);
            fin(entrada);
            return modelo;
        }
    }

    private static void cabecera(DataOutputStream salida, int tipo) throws IOException {
        salida.writeInt(MAGIC);
        salida.writeInt(VERSION);
        salida.writeInt(tipo);
    }

    private static void leerCabecera(DataInputStream entrada, int tipo) throws IOException {
        if (entrada.readInt() != MAGIC || entrada.readInt() != VERSION || entrada.readInt() != tipo) {
            throw new IOException("Checkpoint incompatible. Usa base.tds para entrenar y modelo.tds para predecir.");
        }
    }

    private static void guardarEncoder(DataOutputStream salida, Tokenizador tokenizador, Transformer encoder)
            throws IOException {
        salida.writeInt(encoder.dimension);
        salida.writeInt(encoder.cabezas);
        salida.writeInt(encoder.longitud);
        salida.writeInt(encoder.vocabulario);
        for (String token : tokenizador.vocabulario()) {
            salida.writeUTF(token);
        }
        guardarPesos(salida, encoder.parametros());
    }

    private static Encoder leerEncoder(DataInputStream entrada) throws IOException {
        int dimension = entrada.readInt();
        int cabezas = entrada.readInt();
        int longitud = entrada.readInt();
        int vocabulario = entrada.readInt();
        Transformer encoder = new Transformer(vocabulario, dimension, cabezas, longitud, new Random(0));
        var vocab = new ArrayList<String>(vocabulario);
        for (int i = 0; i < vocabulario; i++) {
            vocab.add(entrada.readUTF());
        }
        leerPesos(entrada, encoder.parametros());
        return new Encoder(new Tokenizador(vocab), encoder);
    }

    private static void guardarPesos(DataOutputStream salida, List<Pesos> parametros) throws IOException {
        for (Pesos p : parametros) {
            for (double peso : p.valor) {
                salida.writeDouble(peso);
            }
        }
    }

    private static void leerPesos(DataInputStream entrada, List<Pesos> parametros) throws IOException {
        for (Pesos p : parametros) {
            for (int i = 0; i < p.valor.length; i++) {
                double valor = entrada.readDouble();
                if (!Double.isFinite(valor)) {
                    throw new IOException("Peso no finito en el checkpoint.");
                }
                p.valor[i] = valor;
            }
        }
    }

    private static void fin(DataInputStream entrada) throws IOException {
        if (entrada.read() != -1) {
            throw new IOException("Sobran bytes en el checkpoint.");
        }
    }
}
