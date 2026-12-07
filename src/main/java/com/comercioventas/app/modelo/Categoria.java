package com.comercioventas.app.modelo;

import java.text.Normalizer;

/**
 * Categorías fijas de la tienda. Cada una tiene un número (1, 2, 3...) para elegirla fácilmente
 * y una letra que forma el ID del producto: Lácteos -> L001, Carnes -> C001, etc.
 */
public final class Categoria {
    private static final String[] NOMBRES = {
        "Lácteos", "Carnes", "Abarrotes", "Bebidas", "Limpieza",
        "Snacks", "Frutas y verduras", "Panadería", "Otros"
    };
    private static final char[] PREFIJOS = {'L', 'C', 'A', 'B', 'H', 'S', 'V', 'N', 'O'};

    /** Mayor número consecutivo por categoría (L999). Se mantiene en 3 dígitos para que el orden por ID sea correcto. */
    public static final int MAX_NUMERO = 999;

    private Categoria() {}

    public static int cantidad() { return NOMBRES.length; }

    /** Las categorías se numeran desde 1. */
    public static boolean esValida(int numero) { return numero >= 1 && numero <= NOMBRES.length; }

    public static String nombre(int numero) { return esValida(numero) ? NOMBRES[numero - 1] : null; }

    public static char prefijo(int numero) { return esValida(numero) ? PREFIJOS[numero - 1] : '?'; }

    /** Texto para mostrar en listas y combos: "1 - Lácteos (L)". */
    public static String etiqueta(int numero) {
        return numero + " - " + nombre(numero) + " (" + prefijo(numero) + ")";
    }

    /** ID con formato letra + 3 dígitos: formatearId(1, 3) = "L003". */
    public static String formatearId(int numero, int consecutivo) {
        return String.format("%c%03d", prefijo(numero), consecutivo);
    }

    /** Número de categoría a partir de la letra del ID, o -1 si ninguna usa esa letra. */
    public static int numeroDePrefijo(char letra) {
        char l = Character.toUpperCase(letra);
        for (int i = 0; i < PREFIJOS.length; i++) if (PREFIJOS[i] == l) return i + 1;
        return -1;
    }

    /** Número de categoría a partir de su nombre (sin importar tildes ni mayúsculas), o -1. */
    public static int numeroDeNombre(String nombre) {
        String buscado = normalizar(nombre);
        for (int i = 0; i < NOMBRES.length; i++) if (normalizar(NOMBRES[i]).equals(buscado)) return i + 1;
        return -1;
    }

    /** Nombre oficial de la categoría; si el texto no corresponde a ninguna devuelve "Otros". */
    public static String canonica(String nombre) {
        int n = numeroDeNombre(nombre);
        return n < 0 ? "Otros" : NOMBRES[n - 1];
    }

    /** Minúsculas y sin tildes, para comparar textos ("Léche" = "leche"). */
    public static String normalizar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().trim();
    }
}
