package utp.transformerds.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import utp.transformerds.data.Texto;

final class Tokenizador {
    static final int CLS = 0;
    static final int MASK = 1;
    static final int UNK = 2;
    static final int NUM = 3;
    private static final List<String> RESERVADOS = List.of("[CLS]", "[MASK]", "[UNK]", "[NUM]");
    private static final Pattern PALABRAS = Pattern.compile(
            "[\\p{L}\\p{M}]+|\\p{N}+(?:[.,:]\\p{N}+)*|\\p{So}");

    private final List<String> vocabulario;
    private final Map<String, Integer> indice = new HashMap<>();

    Tokenizador(List<String> vocabulario) {
        this.vocabulario = List.copyOf(vocabulario);
        if (vocabulario.size() < RESERVADOS.size()
                || !vocabulario.subList(0, RESERVADOS.size()).equals(RESERVADOS)) {
            throw new IllegalArgumentException("Vocabulario incompatible.");
        }
        for (int i = 0; i < vocabulario.size(); i++) {
            if (indice.put(vocabulario.get(i), i) != null) {
                throw new IllegalArgumentException("Token duplicado en el vocabulario.");
            }
        }
    }

    static Tokenizador aprender(List<String> corpus, int maxVocabulario) {
        Map<String, Integer> frecuencias = new HashMap<>();
        for (String texto : corpus) {
            for (String palabra : palabras(texto, Integer.MAX_VALUE)) {
                if (!palabra.equals(RESERVADOS.get(NUM))) {
                    frecuencias.merge(palabra, 1, Integer::sum);
                }
            }
        }
        List<String> vocab = new ArrayList<>(RESERVADOS);
        frecuencias.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(maxVocabulario - vocab.size())
                .map(Map.Entry::getKey)
                .forEach(vocab::add);
        return new Tokenizador(vocab);
    }

    int[] codificar(String texto, int longitud) {
        List<String> palabras = palabras(texto, longitud - 1);
        int[] ids = new int[palabras.size() + 1];
        ids[0] = CLS;
        for (int i = 0; i < palabras.size(); i++) {
            ids[i + 1] = indice.getOrDefault(palabras.get(i), UNK);
        }
        return ids;
    }

    List<String> vocabulario() {
        return vocabulario;
    }

    private static List<String> palabras(String texto, int limite) {
        var coincidencias = PALABRAS.matcher(Texto.normalizar(texto));
        List<String> palabras = new ArrayList<>();
        while (palabras.size() < limite && coincidencias.find()) {
            String palabra = coincidencias.group();
            palabras.add(Character.isDigit(palabra.codePointAt(0)) ? RESERVADOS.get(NUM) : palabra);
        }
        return palabras;
    }
}
