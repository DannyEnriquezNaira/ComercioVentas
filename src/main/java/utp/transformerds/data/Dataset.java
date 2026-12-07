package utp.transformerds.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import utp.transformerds.ds.Estructuras;

public final class Dataset {
    private final Path carpeta;
    private final boolean multi;
    private final Estructuras estructuras;
    private final Set<String> ids = new HashSet<>();
    private final Set<String> textos = new HashSet<>();
    private final String[] clases;
    private final Particion train;
    private final Particion valid;

    public record Particion(Muestra[] muestras, String sha256) {
        public Particion {
            muestras = muestras.clone();
        }

        @Override
        public Muestra[] muestras() {
            return muestras.clone();
        }
    }

    public Dataset(Path carpeta, boolean multi, Estructuras estructuras) throws IOException {
        this.carpeta = carpeta;
        this.multi = multi;
        this.estructuras = estructuras;
        Set<String> etiquetas = new TreeSet<>();
        train = leer("train.csv", etiquetas, true, ids, textos);
        if (etiquetas.size() < 2 || etiquetas.size() > 2048) {
            throw new IllegalArgumentException("train.csv necesita entre 2 y 2048 clases.");
        }
        clases = etiquetas.toArray(String[]::new);
        valid = leer("valid.csv", etiquetas, false, ids, textos);
    }

    public Particion train() { return train; }
    public Particion valid() { return valid; }
    public String[] clases() { return clases.clone(); }

    public Particion cargarTest() throws IOException {
        return leer("test.csv", Set.of(clases), false, new HashSet<>(ids), new HashSet<>(textos));
    }

    private Particion leer(String nombre, Set<String> etiquetas, boolean esTrain,
                           Set<String> idsUsados, Set<String> textosUsados) throws IOException {
        Path ruta = carpeta.resolve(nombre);
        var documento = Csv.leer(ruta);
        var filas = documento.filas();
        if (filas.size() < 2 || !Arrays.equals(filas.get(0), new String[]{"id", "texto", "etiqueta"})) {
            throw new IllegalArgumentException(ruta + ": encabezado esperado id,texto,etiqueta y al menos una fila.");
        }
        Estructuras.Repositorio repositorio = estructuras.repositorio();
        for (int i = 1; i < filas.size(); i++) {
            String[] fila = filas.get(i);
            String lugar = ruta + " [registro " + (i + 1) + "]";
            if (fila.length != 3) {
                throw new IllegalArgumentException(lugar + ": se necesitan tres campos.");
            }
            String[] tags = Arrays.stream(fila[2].split("\\|", -1)).map(String::strip).sorted().toArray(String[]::new);
            if (!multi && tags.length != 1) {
                throw new IllegalArgumentException(lugar + ": usa --modo multi para varias etiquetas.");
            }
            Set<String> actuales = new HashSet<>();
            for (String tag : tags) {
                if (tag.isEmpty() || tag.length() > 128 || !actuales.add(tag)) {
                    throw new IllegalArgumentException(lugar + ": etiqueta vacía, repetida o mayor de 128 caracteres.");
                }
                if (esTrain) {
                    etiquetas.add(tag);
                } else if (!etiquetas.contains(tag)) {
                    throw new IllegalArgumentException(lugar + ": clase ausente en train.csv: " + tag);
                }
            }
            Muestra muestra = new Muestra(fila[0], fila[1], tags);
            if (!idsUsados.add(muestra.id()) || !textosUsados.add(Texto.clave(muestra.texto()))) {
                throw new IllegalArgumentException(lugar + ": ID o texto normalizado repetido en las particiones.");
            }
            if (!repositorio.insertar(muestra)) {
                throw new IllegalStateException("El repositorio rechazó una muestra con ID nuevo: " + muestra.id());
            }
        }
        Muestra[] muestras = repositorio.recorrer();
        if (muestras.length != filas.size() - 1 || repositorio.cantidad() != muestras.length) {
            throw new IllegalStateException("El repositorio debe devolver todas las muestras de " + nombre);
        }
        return new Particion(muestras, documento.sha256());
    }
}
