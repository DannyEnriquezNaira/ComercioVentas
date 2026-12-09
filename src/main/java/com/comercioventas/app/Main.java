package com.comercioventas.app;

import com.comercioventas.app.servicios.ServicioTienda;
import com.comercioventas.app.ui.MenuConsola;
import com.comercioventas.app.ui.VentanaPrincipal;

import javax.swing.JOptionPane;
import java.awt.GraphicsEnvironment;

/**
 * Programa principal de Comercio / Ventas.
 * Se abre una sola interfaz a la vez: las ventanas o el menú de consola.
 * Se elige al iniciar; para cambiar de interfaz hay que cerrar y volver a ejecutar.
 */
public class Main {
    private static final String RUTA_XML = "tienda_datos.xml";
