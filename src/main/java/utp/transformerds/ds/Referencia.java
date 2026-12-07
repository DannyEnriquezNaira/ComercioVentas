package utp.transformerds.ds;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.TreeMap;
import utp.transformerds.data.Muestra;

/** Adaptadores de la biblioteca estándar para usar la IA desde el primer día. */
public final class Referencia implements Estructuras {
    public Repositorio repositorio() {
        return new Repositorio() {
            private final LinkedHashMap<String, Muestra> datos = new LinkedHashMap<>();

            public boolean insertar(Muestra muestra) {
                return datos.putIfAbsent(muestra.id(), muestra) == null;
            }

            public Muestra buscar(String id) { return datos.get(id); }
            public boolean eliminar(String id) { return datos.remove(id) != null; }
            public int cantidad() { return datos.size(); }
            public Muestra[] recorrer() { return datos.values().toArray(Muestra[]::new); }
        };
    }

    public Cola cola() {
        return new Cola() {
            private final ArrayDeque<Solicitud> datos = new ArrayDeque<>();

            public void encolar(Solicitud solicitud) { datos.addLast(solicitud); }
            public Solicitud frente() { return datos.peekFirst(); }
            public Solicitud desencolar() { return datos.pollFirst(); }
            public int cantidad() { return datos.size(); }
        };
    }

    public Pila pila() {
        return new Pila() {
            private final ArrayDeque<Resultado> datos = new ArrayDeque<>();

            public void apilar(Resultado resultado) { datos.addFirst(resultado); }
            public Resultado cima() { return datos.peekFirst(); }
            public Resultado desapilar() { return datos.pollFirst(); }
            public int cantidad() { return datos.size(); }
        };
    }

    public Indice abb() { return new IndiceJdk(); }
    public Indice avl() { return new IndiceJdk(); }

    private static final class IndiceJdk implements Indice {
        private final TreeMap<Long, Resultado> datos = new TreeMap<>();

        public boolean insertar(Resultado resultado) {
            return datos.putIfAbsent(resultado.id(), resultado) == null;
        }

        public Resultado buscar(long id) { return datos.get(id); }
        public boolean eliminar(long id) { return datos.remove(id) != null; }
        public Resultado[] enOrden() { return datos.values().toArray(Resultado[]::new); }
        public int cantidad() { return datos.size(); }
        public int altura() { return -1; }
    }

    public Etiquetas etiquetas() {
        return (clases, etiquetas) -> {
            var indices = new java.util.HashMap<String, Integer>();
            for (int i = 0; i < clases.length; i++) {
                indices.put(clases[i], i);
            }
            var usados = new java.util.HashSet<Integer>();
            int[] salida = new int[etiquetas.length];
            for (int i = 0; i < etiquetas.length; i++) {
                Integer indice = indices.get(etiquetas[i]);
                if (indice == null || !usados.add(indice)) {
                    throw new IllegalArgumentException("Etiqueta desconocida o repetida: " + etiquetas[i]);
                }
                salida[i] = indice;
            }
            return salida;
        };
    }

    public Matriz matriz(int clases, boolean multi) {
        return new Matriz() {
            private final int[][] tabla = new int[clases][multi ? 4 : clases];

            public void registrar(int[] reales, int[] predichas) {
                if (!multi) {
                    tabla[reales[0]][predichas[0]]++;
                    return;
                }
                var realesSet = indices(reales);
                var predichasSet = indices(predichas);
                for (int k = 0; k < clases; k++) {
                    int filaBinaria = realesSet.contains(k) ? 2 : 0;
                    int columnaBinaria = predichasSet.contains(k) ? 1 : 0;
                    tabla[k][filaBinaria + columnaBinaria]++;
                }
            }

            private java.util.Set<Integer> indices(int[] valores) {
                Objects.requireNonNull(valores);
                var indices = new java.util.HashSet<Integer>();
                for (int valor : valores) {
                    indices.add(valor);
                }
                return indices;
            }

            public int[][] copia() {
                return java.util.Arrays.stream(tabla).map(int[]::clone).toArray(int[][]::new);
            }
        };
    }
}
