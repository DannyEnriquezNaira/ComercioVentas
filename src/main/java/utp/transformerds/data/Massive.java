package utp.transformerds.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;

/** Produce el subconjunto del curso a partir del es-ES.jsonl oficial de MASSIVE 1.1. */
public final class Massive {
    private static final Set<String> CLASES = Set.of(
            "alarm_set", "calendar_set", "cooking_recipe", "email_sendemail", "play_music", "weather_query");
    private static final Set<String> CAMPOS_REQUERIDOS = Set.of("id", "locale", "partition", "intent", "utt");
    private static final Pattern CAMPO = Pattern.compile(
            "\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private Massive() {}

    private record Entrada(String id, String particion, String intencion, String texto) {}

    public static void preparar(Path origen, Path destino) throws IOException {
        Map<String, ArrayList<Entrada>> origenPorParticion = Map.of(
                "train", new ArrayList<>(), "dev", new ArrayList<>(), "test", new ArrayList<>());
        Set<String> ids = new HashSet<>();
        try (var entrada = Files.newBufferedReader(origen)) {
            for (String linea; (linea = entrada.readLine()) != null;) {
                if (linea.isBlank()) {
                    continue;
                }
                Map<String, String> valores = new HashMap<>();
                var campos = CAMPO.matcher(linea);
                while (campos.find()) {
                    String clave = campos.group(1);
                    if (CAMPOS_REQUERIDOS.contains(clave)) {
                        valores.putIfAbsent(clave, desescapar(campos.group(2)));
                    }
                }
                if (!"es-ES".equals(valores.get("locale")) || valores.size() != CAMPOS_REQUERIDOS.size()
                        || !origenPorParticion.containsKey(valores.getOrDefault("partition", ""))
                        || !ids.add(valores.get("id")) || valores.get("utt").isBlank()) {
                    throw new IllegalArgumentException("Se esperaba es-ES.jsonl oficial con ID único: " + valores);
                }
                Entrada registro = new Entrada("es-ES-" + valores.get("id"), valores.get("partition"),
                        valores.get("intent"), valores.get("utt").strip());
                origenPorParticion.get(registro.particion()).add(registro);
            }
        }
        Set<String> vistos = new HashSet<>();
        var train = origenPorParticion.get("train");
        Collections.shuffle(train, new Random(2026));
        Csv.guardar(destino.resolve("train.csv"), subconjunto(train, vistos, 160, "train"));

        // El corpus sin etiquetas se construye solo con la partición oficial train.
        StringBuilder corpus = new StringBuilder();
        int n = 0;
        for (Entrada entrada : train) {
            if (!CLASES.contains(entrada.intencion()) && vistos.add(Texto.clave(entrada.texto()))) {
                corpus.append(entrada.texto().replaceAll("\\R", " ")).append('\n');
                if (++n == 6000) {
                    break;
                }
            }
        }
        if (n == 0) {
            throw new IllegalArgumentException("Falta el corpus complementario de la partición train.");
        }
        Csv.guardar(destino.resolve("pretrain.txt"), corpus);
        System.out.println("Corpus MLM: " + n + " textos de otras intenciones de train.");

        var dev = origenPorParticion.get("dev");
        Collections.shuffle(dev, new Random(2027));
        Csv.guardar(destino.resolve("valid.csv"), subconjunto(dev, vistos, 32, "valid"));

        var test = origenPorParticion.get("test");
        Collections.shuffle(test, new Random(2028));
        Csv.guardar(destino.resolve("test.csv"), subconjunto(test, vistos, 48, "test"));
    }

    private static String subconjunto(ArrayList<Entrada> entradas, Set<String> vistos, int limite, String nombre) {
        StringBuilder csv = new StringBuilder(Csv.fila("id", "texto", "etiqueta"));
        Map<String, Integer> porClase = new java.util.TreeMap<>();
        for (Entrada entrada : entradas) {
            String clase = entrada.intencion();
            if (CLASES.contains(clase) && porClase.getOrDefault(clase, 0) < limite
                    && vistos.add(Texto.clave(entrada.texto()))) {
                csv.append(Csv.fila(entrada.id(), entrada.texto(), clase));
                porClase.merge(clase, 1, Integer::sum);
            }
        }
        if (porClase.size() != CLASES.size()) {
            throw new IllegalArgumentException("Faltan clases en " + nombre);
        }
        System.out.println(nombre + ": " + porClase);
        return csv.toString();
    }

    private static String desescapar(String texto) {
        StringBuilder salida = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c != '\\') {
                salida.append(c);
                continue;
            }
            switch (texto.charAt(++i)) {
                case 'u' -> {
                    salida.append((char) Integer.parseInt(texto.substring(i + 1, i + 5), 16));
                    i += 4;
                }
                case '"', '\\', '/' -> salida.append(texto.charAt(i));
                case 'b' -> salida.append('\b');
                case 'f' -> salida.append('\f');
                case 'n' -> salida.append('\n');
                case 'r' -> salida.append('\r');
                case 't' -> salida.append('\t');
                default -> throw new IllegalArgumentException("Escape JSON inválido.");
            }
        }
        return salida.toString();
    }
}
