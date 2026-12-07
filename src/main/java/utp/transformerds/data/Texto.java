package utp.transformerds.data;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Texto {
    private static final Pattern SEPARADORES = Pattern.compile("[^\\p{L}\\p{M}\\p{N}\\p{S}]+");

    private Texto() {}

    public static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }

    public static String clave(String texto) {
        String normal = normalizar(texto);
        String clave = SEPARADORES.matcher(normal).replaceAll(" ").strip();
        return clave.isEmpty() ? normal.strip() : clave;
    }
}
