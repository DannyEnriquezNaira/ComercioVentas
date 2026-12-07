package com.comercioventas.app.estructuras;

/** Condición que cumple o no un elemento (para búsquedas secuenciales). */
public interface Filtro<T> {
    boolean cumple(T elemento);
}
