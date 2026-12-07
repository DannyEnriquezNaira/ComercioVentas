package com.comercioventas.app.modelo;

/** Genera el texto de una boleta de venta (simulación) a partir de una venta registrada. */
public final class Boleta {
    private static final double IGV = 0.18;
    private static final int ANCHO_DESC = 22;

    private Boleta() {}

    /** Número de boleta = número consecutivo de la venta (V001 -> 1). */
    public static int numero(Venta v) {
        try { return Integer.parseInt(v.getId().replaceAll("[^0-9]", "")); }
        catch (NumberFormatException e) { return 0; }
    }

    public static String texto(Venta v) {
        String linea = "===============================================";
        String fina  = "-----------------------------------------------";
        double total = v.getTotal();
        double base = Math.round(total / (1 + IGV) * 100.0) / 100.0;   // los precios ya incluyen IGV
        double igv = Math.round((total - base) * 100.0) / 100.0;

        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append(centrar("COMERCIO / VENTAS", linea.length())).append('\n');
        sb.append(centrar("BOLETA DE VENTA (SIMULACIÓN)", linea.length())).append('\n');
        sb.append(linea).append('\n');
        sb.append(String.format("BOLETA N° %03d%n", numero(v)));
        if (v.isAnulada()) sb.append(centrar("*** BOLETA ANULADA ***", linea.length())).append('\n');
        sb.append("Fecha  : ").append(v.fechaTexto()).append('\n');
        sb.append("Cliente: ").append(v.getCliente()).append('\n');
        if (!v.getDni().isEmpty()) sb.append("DNI    : ").append(v.getDni()).append('\n');
        sb.append(fina).append('\n');
        sb.append(String.format("%4s  %-" + ANCHO_DESC + "s %8s %9s%n", "CANT", "DESCRIPCIÓN", "P.UNIT", "IMPORTE"));
        sb.append(fina).append('\n');
        for (LineaVenta l : v.getLineas()) {
            String desc = l.getNombreProducto();
            if (desc.length() > ANCHO_DESC) desc = desc.substring(0, ANCHO_DESC);
            sb.append(String.format("%4d  %-" + ANCHO_DESC + "s %8.2f %9.2f%n",
                    l.getCantidad(), desc, l.getPrecioUnitario(), l.getSubtotal()));
        }
        sb.append(fina).append('\n');
        sb.append(String.format("%-30s S/ %12.2f%n", "OP. GRAVADA", base));
        sb.append(String.format("%-30s S/ %12.2f%n", "IGV (18%)", igv));
        sb.append(String.format("%-30s S/ %12.2f%n", "TOTAL A PAGAR", total));
        sb.append(linea).append('\n');
        sb.append(centrar("¡Gracias por su compra!", linea.length())).append('\n');
        sb.append(centrar("Documento de práctica, sin validez tributaria", linea.length())).append('\n');
        return sb.toString();
    }

    private static String centrar(String t, int ancho) {
        int esp = Math.max(0, (ancho - t.length()) / 2);
        return " ".repeat(esp) + t;
    }
}
