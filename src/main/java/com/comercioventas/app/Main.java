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

public static void main(String[] args) {
        ServicioTienda servicio = new ServicioTienda(RUTA_XML);
        try {
            if (servicio.cargar()) System.out.println("Datos cargados desde " + RUTA_XML);
            else System.out.println("No hay datos guardados todavía (use la opción 12 del menú o Sistema > Cargar datos de ejemplo).");
        } catch (Exception e) {
            System.out.println("No se pudo leer " + RUTA_XML + ": " + e.getMessage());
        }
        boolean usarDashboard = false;
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("(Este equipo no tiene entorno gráfico: se usará solo la consola.)");
        } else {
    
            Object[] opciones = {"Dashboard (ventanas)", "Consola (menú)"};
            int r = JOptionPane.showOptionDialog(null,
                    "¿Con qué interfaz desea trabajar?\n(Se abre una sola a la vez)",
                    "Comercio / Ventas - Tienda", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,

                    null, opciones, opciones[0]);
            if (r == JOptionPane.CLOSED_OPTION) { System.exit(0); return; }   // cerró el cuadro: no abrir nada
                        usarDashboard = (r == 0);
        }

        if (usarDashboard) {
            // true: al cerrar el dashboard pregunta si guarda y termina el programa
            VentanaPrincipal.abrir(servicio, true);
            

        } else {
            new MenuConsola(servicio, false).iniciar();
            System.exit(0);
        }
    }
}



