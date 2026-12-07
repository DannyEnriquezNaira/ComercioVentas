package utp.transformerds.ds;

import java.util.Objects;

public record Resultado(Solicitud solicitud, String[] clases, double[] probabilidades, String[] etiquetas) {
    public Resultado {
        Objects.requireNonNull(solicitud);
        clases = clases.clone();
        probabilidades = probabilidades.clone();
        etiquetas = etiquetas.clone();
    }

    public long id() {
        return solicitud.id();
    }

    @Override
    public String[] clases() {
        return clases.clone();
    }

    @Override
    public double[] probabilidades() {
        return probabilidades.clone();
    }

    @Override
    public String[] etiquetas() {
        return etiquetas.clone();
    }
}
