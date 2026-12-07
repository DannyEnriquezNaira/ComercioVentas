package utp.transformerds.data;

import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PushbackReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class Csv {
    private Csv() {}

    public record Documento(List<String[]> filas, String sha256) {}

    public static Documento leer(Path ruta) throws IOException {
        var digest = Archivos.digestSha256();
        try (var flujo = new DigestInputStream(Files.newInputStream(ruta), digest);
             var entrada = new PushbackReader(new BufferedReader(
                     new InputStreamReader(flujo, StandardCharsets.UTF_8.newDecoder())))) {
            int primer = entrada.read();
            if (primer != 0xfeff && primer != -1) {
                entrada.unread(primer);
            }
            return new Documento(leerFilas(entrada), Archivos.hexadecimal(digest));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(ruta + ": " + e.getMessage(), e);
        }
    }

    private static List<String[]> leerFilas(Reader entrada) throws IOException {
        List<String[]> filas = new ArrayList<>();
        List<String> fila = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        boolean cierre = false;
        boolean trasCr = false;
        for (int c; (c = entrada.read()) != -1;) {
            if (trasCr) {
                trasCr = false;
                if (c == '\n') {
                    continue;
                }
            }
            if (entreComillas) {
                if (c == '"') {
                    entreComillas = false;
                    cierre = true;
                } else {
                    campo.append((char) c);
                }
                continue;
            }
            switch (c) {
                case '"' -> {
                    if (cierre) {
                        campo.append('"');
                    } else if (!campo.isEmpty()) {
                        throw malFormado(filas.size());
                    }
                    entreComillas = true;
                    cierre = false;
                }
                case ',' -> {
                    fila.add(campo.toString());
                    campo.setLength(0);
                    cierre = false;
                }
                case '\r', '\n' -> {
                    fila.add(campo.toString());
                    agregar(filas, fila);
                    campo.setLength(0);
                    cierre = false;
                    trasCr = c == '\r';
                }
                default -> {
                    if (cierre) {
                        throw malFormado(filas.size());
                    }
                    campo.append((char) c);
                }
            }
        }
        if (entreComillas) {
            throw malFormado(filas.size());
        }
        if (!fila.isEmpty() || !campo.isEmpty() || cierre) {
            fila.add(campo.toString());
            agregar(filas, fila);
        }
        return filas;
    }

    private static void agregar(List<String[]> filas, List<String> fila) {
        if (fila.size() != 1 || !fila.get(0).isBlank()) {
            filas.add(fila.toArray(String[]::new));
        }
        fila.clear();
    }

    private static IllegalArgumentException malFormado(int anteriores) {
        return new IllegalArgumentException("comillas inválidas en el registro " + (anteriores + 1));
    }

    public static String fila(String... campos) {
        return Arrays.stream(campos).map(Csv::escapar).collect(Collectors.joining(",")) + "\n";
    }

    private static String escapar(String campo) {
        if (campo.indexOf(',') >= 0 || campo.indexOf('"') >= 0
                || campo.indexOf('\n') >= 0 || campo.indexOf('\r') >= 0) {
            return "\"" + campo.replace("\"", "\"\"") + "\"";
        }
        return campo;
    }

    public static void guardar(Path ruta, CharSequence csv) throws IOException {
        Archivos.guardar(ruta, salida -> salida.write(csv.toString().getBytes(StandardCharsets.UTF_8)));
    }
}
