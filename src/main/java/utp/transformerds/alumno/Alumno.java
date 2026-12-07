package utp.transformerds.alumno;

import utp.transformerds.ds.Estructuras;

/** Selección de las implementaciones que se evaluarán en la entrega. */
public final class Alumno implements Estructuras {
    public Repositorio repositorio() { return new RepositorioEnlazado(); }
    public Cola cola() { return new ColaInferencia(); }
    public Pila pila() { return new PilaHistorial(); }
    public Indice abb() { return new IndiceAbb(); }
    public Indice avl() { return new IndiceAvl(); }
    public Etiquetas etiquetas() { return new ArregloEtiquetas(); }
    public Matriz matriz(int clases, boolean multi) { return new MatrizConfusion(clases, multi); }
}
