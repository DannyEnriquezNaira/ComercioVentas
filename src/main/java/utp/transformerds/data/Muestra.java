package utp.transformerds.data;

import java.util.Objects;

public record Muestra(String id, String texto, String[] etiquetas) {
    public Muestra {
        id = Objects.requireNonNull(id).strip();
        texto = Objects.requireNonNull(texto).strip();
        etiquetas = Objects.requireNonNull(etiquetas).clone();
        if (id.isEmpty() || texto.isEmpty() || etiquetas.length == 0) {
            throw new IllegalArgumentException("La muestra necesita ID, texto y al menos una etiqueta.");
        }
    }

    @Override
    public String[] etiquetas() {
        return etiquetas.clone();
    }
}
