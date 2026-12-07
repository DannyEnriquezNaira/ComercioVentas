package com.comercioventas.app.modelo;

/**
 * Cliente registrado en la tienda. Se identifica por su DNI (8 dígitos, no se repite),
 * porque el nombre sí puede repetirse entre personas distintas.
 */
public class ClienteRegistrado {
    public static final int LARGO_DNI = 8;

    private final String dni;
    private final String nombre;   // nombre y apellido

    public ClienteRegistrado(String dni, String nombre) {
        this.dni = dni;
        this.nombre = nombre;
    }

    public String getDni() { return dni; }
    public String getNombre() { return nombre; }

    /** true si el texto tiene exactamente 8 dígitos. */
    public static boolean dniValido(String dni) {
        if (dni == null || dni.length() != LARGO_DNI) return false;
        for (int i = 0; i < dni.length(); i++) {
            char c = dni.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    @Override
    public String toString() { return nombre + " (DNI " + dni + ")"; }
}
