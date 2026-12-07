package com.comercioventas.app.ui;

import com.comercioventas.app.ia.AsistenteIA;
import com.comercioventas.app.servicios.ServicioTienda;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Chat con el asistente de IA (modelo Transformer) para consultar y operar la tienda con lenguaje natural. */
public class VentanaAsistente extends JDialog {
    private final AsistenteIA asistente;
    private final JTextArea conversacion = new JTextArea();
    private final JTextField entrada = new JTextField();

    public VentanaAsistente(Frame padre, ServicioTienda servicio) throws Exception {
        super(padre, "Asistente con IA - Transformer", false);
        asistente = AsistenteIA.cargar(servicio);
        setSize(760, 560);
        setLocationRelativeTo(padre);
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel ayuda = new JLabel("<html><b>Pregunte en lenguaje natural.</b> Ejemplos: \"cuánto cuesta la leche\", \"qué se está agotando\", "
                + "\"agrega 20 unidades de arroz\", \"cuánto hemos vendido\", \"historial del dni 45871236\", \"muéstrame la boleta 1\", \"quién sigue en la fila\"</html>");
        add(ayuda, BorderLayout.NORTH);

        conversacion.setEditable(false);
        conversacion.setLineWrap(true);
        conversacion.setWrapStyleWord(true);
        conversacion.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        add(new JScrollPane(conversacion), BorderLayout.CENTER);

        JButton enviar = new JButton("Enviar");
        JPanel abajo = new JPanel(new BorderLayout(6, 0));
        abajo.add(entrada, BorderLayout.CENTER);
        abajo.add(enviar, BorderLayout.EAST);
        add(abajo, BorderLayout.SOUTH);

        enviar.addActionListener(e -> enviar());
        entrada.addActionListener(e -> enviar());
        agregar("[Motor: " + asistente.modo() + "]");
        agregar("Asistente: Hola, soy el asistente de la tienda. Escriba \"ejemplos\" para ver todo lo que puede preguntarme.\n");
    }

    private void enviar() {
        String texto = entrada.getText().trim();
        if (texto.isEmpty()) return;
        entrada.setText("");
        agregar("Usted: " + texto);
        AsistenteIA.Respuesta r = asistente.consultar(texto, pregunta ->
                JOptionPane.showConfirmDialog(this, pregunta, "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION);
        if (asistente.isDepuracion() && !r.intencion().equals("-")) agregar(r.traza());
        agregar("Asistente: " + r.mensaje() + "\n");
    }

    private void agregar(String linea) {
        conversacion.append(linea + "\n");
        conversacion.setCaretPosition(conversacion.getDocument().getLength());
    }
}
