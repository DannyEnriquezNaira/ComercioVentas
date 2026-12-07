package utp.transformerds.ds;

import java.util.Objects;

public record Solicitud(long id, String texto) {
    public Solicitud {
        texto = Objects.requireNonNull(texto).strip();
        if (id < 1 || texto.isEmpty()) {
            throw new IllegalArgumentException("La solicitud necesita un ID positivo y texto.");
        }
    }
}
