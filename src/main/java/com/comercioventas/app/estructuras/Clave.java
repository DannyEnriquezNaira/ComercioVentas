package com.comercioventas.app.estructuras;

/** Extrae la clave de texto de un elemento (para la búsqueda binaria). */
public interface Clave<T> {
    String de(T elemento);
}
