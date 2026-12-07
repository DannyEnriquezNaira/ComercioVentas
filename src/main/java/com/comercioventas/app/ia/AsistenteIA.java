package com.comercioventas.app.ia;

import com.comercioventas.app.estructuras.pila.Pila;
import com.comercioventas.app.modelo.Boleta;
import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.modelo.Venta;
import com.comercioventas.app.servicios.ServicioTienda;
import utp.transformerds.ai.Ajuste;
import utp.transformerds.ai.Clasificador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Asistente con IA de la tienda.
 *
 * Flujo: texto libre del usuario -> TRANSFORMER (TransformerDS) clasifica la INTENCIÓN ->
 * se extraen los datos (producto, cantidad, DNI, N° de boleta) -> se ejecuta la operación real
 * sobre ServicioTienda. El modelo se entrenó con el dataset "tienda" (ver carpeta ia/).
 *
 * Seguridad: si la confianza del modelo es baja no se ejecuta nada, y reponer stock
 * (única intención que modifica datos) pide confirmación al usuario.
 */
public final class AsistenteIA {
    /** Confianza mínima para actuar sobre la intención detectada. */
    public static final double UMBRAL_CONFIANZA = 0.60;
    private static final int UMBRAL_STOCK_BAJO = 10;
    private static final String[] RUTAS_MODELO = {"ia/tienda_modelo.tds", "tienda_modelo.tds"};

    /** Pregunta sí/no al usuario (consola o ventana). */
    public interface Confirmador { boolean confirmar(String pregunta); }

    /** Resultado de una consulta: lo que entendió la IA y la respuesta de la tienda. */
    public record Respuesta(String intencion, double confianza, String ranking, String mensaje) {
        public String traza() {
            return String.format("[IA] intención: %s (%.1f%%)  |  %s", intencion, confianza * 100, ranking);
        }
    }

    private static final Pattern DNI = Pattern.compile("(?<!\\d)\\d{8}(?!\\d)");
    private static final Pattern NUMERO = Pattern.compile("(?<!\\d)\\d{1,7}(?!\\d)(?!\\s?(?:kg|gr|g|ml|l|lt|litros?)\\b)");
    private static final String PARADAS = " de la el los las del con en y x por para un una al a ";

    private final ServicioTienda tienda;
    private final Clasificador modelo;
    private final Pila<String> historial = new Pila<>();
    private boolean depuracion = false;

    private AsistenteIA(ServicioTienda tienda, Clasificador modelo) {
        this.tienda = tienda;
        this.modelo = modelo;
    }

    /** Carga el modelo entrenado (ia/tienda_modelo.tds). */
    public static AsistenteIA cargar(ServicioTienda tienda) throws IOException {
        for (String ruta : RUTAS_MODELO) {
            if (Files.exists(Path.of(ruta))) return new AsistenteIA(tienda, Ajuste.cargar(Path.of(ruta)));
        }
        throw new IOException("No se encontró el modelo de IA (ia/tienda_modelo.tds). "
                + "Ejecute el programa desde la carpeta del proyecto.");
    }

    /** Describe con qué motor responde el asistente. */
    public String modo() {
        return "IA propia del programa (Transformer + reglas, sin conexión externa)";
    }

    /** Con depuración activa (comando /debug) se muestra qué entendió el modelo. */
    public boolean isDepuracion() { return depuracion; }

    public String ultimaConsulta() { return historial.verCima(); }
    public int consultasRealizadas() { return historial.getTamanio(); }

    // ================= CLASIFICACIÓN (Transformer) =================

    public Respuesta consultar(String texto, Confirmador confirmador) {
        texto = texto == null ? "" : texto.trim();
        if (texto.isEmpty()) return new Respuesta("-", 0, "-", "Escriba una consulta, por ejemplo: \"cuánto cuesta la leche\".");
        if (texto.equalsIgnoreCase("/debug")) {
            depuracion = !depuracion;
            return new Respuesta("-", 0, "-", "Modo depuración " + (depuracion ? "activado" : "desactivado") + ".");
        }
        String norm = normalizar(texto);
        String conv = conversacion(norm);
        if (conv != null) return new Respuesta("conversacion", 1.0, "local", conv);
        String inf = informeLocal(norm);
        if (inf != null) return new Respuesta("informe", 1.0, "informe local", inf);
        if (pideAyuda(norm)) return new Respuesta("ayuda", 1.0, "ayuda", ejemplos(norm));
        var salida = modelo.predecir(norm);
        String[] clases = modelo.clases();
        double[] p = salida.probabilidades();
        int mejor = salida.indices()[0];
        int segundo = -1;
        for (int i = 0; i < p.length; i++) if (i != mejor && (segundo < 0 || p[i] > p[segundo])) segundo = i;
        historial.apilar(texto);

        String porReglas = intencionPorReglas(norm, texto, clases[mejor]);
        String intencion = porReglas != null ? porReglas : clases[mejor];
        double confianza = porReglas != null ? 1.0 : p[mejor];
        String ranking = String.format("modelo: %s %.0f%%, %s %.0f%%%s", clases[mejor], p[mejor] * 100, clases[segundo], p[segundo] * 100,
                porReglas != null ? " | corregido por reglas -> " + porReglas : "");

        boolean entendida = confianza >= UMBRAL_CONFIANZA;
        String local;
        if (!entendida) {
            local = "No estoy seguro de lo que pide (¿\"" + descripcion(intencion) + "\" o \"" + descripcion(clases[segundo])
                    + "\"?). Reformule la consulta o escriba \"ejemplos\" para ver qué puede preguntarme.";
        } else {
            local = ejecutar(intencion, texto, confirmador);
        }

        String mensaje = local;
        return new Respuesta(intencion, confianza, ranking, mensaje);
    }

    // ================= REGLAS LÉXICAS (corrigen al modelo cuando hay evidencia inequívoca) =================

    private static boolean tiene(String norm, String alternativas) {
        return Pattern.compile("\\b(?:" + alternativas + ")\\b").matcher(norm).find();
    }

    /** Devuelve una intención solo si el texto trae palabras/datos inequívocos; si no, null y decide el modelo. */
    private String intencionPorReglas(String norm, String texto, String intencionModelo) {
        boolean hayProducto = encontrar(norm).length > 0;
        if (DNI.matcher(texto).find()) return "historial_cliente";
        if (tiene(norm, "boletas?|comprobantes?") && primerNumero(texto) != null) return "emitir_boleta";
        if (hayProducto && primerNumero(texto) != null
                && tiene(norm, "agrega|agregar|agregame|repon|reponer|reponme|suma|sumar|sumale|ingresa|ingresar|anade|anadir|aumenta|incrementa|llegaron|llegaron|llego|recibi|carga|registra|trajo"))
            return "reponer_stock";
        if (!hayProducto) {
            if (tiene(norm, "fila|esperando|espera|esperan|siguiente cliente|quien sigue|por atender|a quien atiendo|turno")) return "ver_fila";
            if (tiene(norm, "vendido|vendimos|vendio|ventas|recaudado|recaudo|facturado|ingresos|se vende mas|vende mas|mas vendido|ganado|balance|reporte|caja"))
                return "reporte_ventas";
            if (tiene(norm, "agotando|agotado|agotados|agotarse|acabando|acaba|acabarse|acaban|poco stock|stock bajo|poca existencia|falta reponer|faltan reponer|por reponer|a reponer|casi no hay|casi no queda"))
                return "stock_bajo";
        }
        if (hayProducto) {
            boolean precio = tiene(norm, "precio|cuesta|cuestan|vale|valen|costo|cobro|cobran|cobrar|a cuanto|cuanto esta|cuanto sale|cuanto es|a como");
            boolean existencias = tiene(norm, "stock|unidad|unidades|quedan|queda|inventario|existencia|existencias|disponible|disponibles|tenemos|tengo|hay");
            if (precio && !existencias) return "consultar_precio";
            if (existencias && !precio) return "consultar_stock";
            if (precio) return intencionModelo.equals("consultar_stock") ? "consultar_stock" : "consultar_precio";
        }
        return null;
    }

    private static String descripcion(String intencion) {
        switch (intencion) {
            case "consultar_precio": return "consultar un precio";
            case "consultar_stock": return "consultar el stock";
            case "stock_bajo": return "ver productos con poco stock";
            case "reponer_stock": return "reponer stock";
            case "reporte_ventas": return "ver el reporte de ventas";
            case "historial_cliente": return "ver el historial de un cliente";
            case "emitir_boleta": return "emitir una boleta";
            case "ver_fila": return "ver la fila de clientes";
            default: return "otra cosa";
        }
    }

    // ================= CONVERSACIÓN E INFORMES (locales) =================

    private static final String SALUDO_INICIO = "^(hola|ola|hey|buenas(?: tardes| noches| dias)?|buenos dias|buen dia|saludos)\\b[ ,.!]*";

    /** Saludos, gracias y despedidas. Devuelve null si el texto trae una consulta de verdad. */
    private String conversacion(String norm) {
        String t = norm.replaceAll("[¿?¡!.,;]", " ").trim().replaceAll("\\s+", " ");
        String resto = t.replaceFirst(SALUDO_INICIO, "").trim();
        if (!resto.equals(t) && resto.matches("|asistente|ia|bot|amigo|que tal|como estas|como te va|como andas")) {
            String saludo = t.startsWith("buenos dias") || t.startsWith("buen dia") ? "¡Buenos días!"
                    : t.startsWith("buenas tardes") ? "¡Buenas tardes!" : t.startsWith("buenas noches") ? "¡Buenas noches!" : "¡Hola!";
            return saludo + " Soy el asistente de la tienda. ¿En qué te puedo ayudar? Puedo darte precios y stock, diagnosticar el inventario, "
                    + "hacer informes de ventas y clientes, o ayudarte a reponer productos. Escribe \"ejemplos\" para ver todo lo que puedes pedirme.";
        }
        if (tiene(t, "como estas|como te va|como andas|que tal estas")) return "Muy bien, listo para ayudarte con la tienda. ¿Qué necesitas?";
        if (tiene(t, "gracias|muchas gracias|te lo agradezco|genial gracias")) return "¡De nada! ¿Necesitas algo más?";
        if (t.split(" ").length <= 4 && tiene(t, "adios|chau|chao|hasta luego|nos vemos|hasta pronto"))
            return "¡Hasta luego! Cuando necesites algo de la tienda, aquí estaré.";
        if (tiene(t, "quien eres|que eres|como te llamas|tu nombre"))
            return "Soy el asistente de IA de ComercioVentas. Un modelo Transformer entiende lo que escribes y consulto los datos reales de la tienda: "
                    + "precios, stock, ventas, clientes, boletas y la fila. También hago diagnósticos e informes.";
        return null;
    }

    /** Diagnósticos e informes calculados en local. Devuelve null si el texto no los pide. */
    private String informeLocal(String norm) {
        if (encontrar(norm).length > 0 && !tiene(norm, "diagnostic\\w*|informe|reporte general|resumen general")) return null;
        Informes inf = new Informes(tienda);
        boolean pideInforme = tiene(norm, "informes?|diagnostic\\w*|analisis|resumen|panorama|auditoria|estado");
        if (tiene(norm, "que (?:debo|tengo que|hay que|conviene) (?:reponer|comprar|pedir)|que reponer|prioridad de reposicion|recomienda\\w* reponer|que compro|que pido al proveedor|que le pido al proveedor"))
            return inf.recomendaciones();
        if (tiene(norm, "informe general|informe completo|resumen general|como (?:esta|va|anda) la tienda|estado de la tienda|panorama general|diagnostico general|diagnostico de la tienda|diagnostico completo"))
            return inf.informeGeneral();
        if (tiene(norm, "informes? de clientes?|analisis de clientes|mejores clientes|top clientes|clientes frecuentes|mis clientes"))
            return inf.informeClientes();
        if (tiene(norm, "informes? de ventas?|analisis de ventas?|como (?:van|andan) las ventas|rendimiento de ventas|resumen de ventas")) return inf.informeVentas();
        if (tiene(norm, "diagnostic\\w*|estado del? (?:inventario|stock|almacen)|salud del inventario|como (?:esta|anda) el (?:inventario|stock|almacen)|auditoria de stock|informe de (?:inventario|stock)|analisis del? (?:inventario|stock)")) {
            return tiene(norm, "stock|inventario|almacen|existencias") ? inf.diagnosticoInventario() : inf.informeGeneral();
        }
        if (pideInforme && norm.split("\\s+").length <= 3 && tiene(norm, "informes?|reporte")) return Informes.menu();
        return null;
    }

    // ================= AYUDA: "dame ejemplos de qué puedo preguntarte" =================

    private static boolean pideAyuda(String norm) {
        return tiene(norm, "ejemplos?|ayuda|ayudame|help|comandos|opciones|menu|que puedo (?:preguntar|preguntarte|decir|decirte|hacer|pedir|pedirte|consultar)"
                + "|que (?:sabes|puedes|haces|sabes hacer|puedes hacer)|como (?:te )?(?:pregunto|uso|se usa|funciona)|para que sirves|que eres");
    }

    /** Ejemplos con datos reales de la tienda; si la frase menciona un tema ("ejemplos de precios") solo da ese tema. */
    private String ejemplos(String norm) {
        Producto[] ps = tienda.listar();
        String a = ps.length > 0 ? palabra(ps[0]) : "leche";
        String b = ps.length > 1 ? palabra(ps[1]) : "arroz";
        String c = ps.length > 2 ? palabra(ps[2]) : "gaseosa";
        ClienteRegistrado[] cs = tienda.listarClientes();
        String dni = cs.length > 0 ? cs[0].getDni() : "45871236";
        String boleta = tienda.cantidadVentas() > 0 ? "1" : "1";

        String[][] temas = {
            {"precio|precios|cuesta|costo", "PRECIOS", "cuánto cuesta " + a + "\n  cuánto está el " + b + "\n  a cuánto vendemos " + c + "\n  precio de " + b},
            {"stock|unidades|inventario|existencias", "STOCK DE UN PRODUCTO", "cuántas unidades de " + a + " quedan\n  hay " + b + "\n  cuánto stock tiene " + c + "\n  tenemos " + a},
            {"agotando|acabando|poco stock|bajo|agotados", "PRODUCTOS CON POCO STOCK", "qué se está acabando\n  qué productos se están agotando\n  productos con menos de 10 unidades"},
            {"reponer|reposicion|agregar|agrega|ingresar|llegaron", "REPONER STOCK (pide confirmación)", "agrega 20 unidades de " + a + "\n  llegaron 30 de " + b + "\n  repón 15 de " + c},
            {"ventas|vendido|reporte|vendimos|recaudado", "REPORTE DE VENTAS", "cuánto hemos vendido\n  cuál es el producto más vendido\n  dame el reporte de ventas\n  cuántas boletas hemos emitido"},
            {"historial|clientes?|dni|compras", "HISTORIAL DE UN CLIENTE", "historial del dni " + dni + "\n  qué compró el cliente " + dni + "\n  cuánto ha gastado el dni " + dni},
            {"boletas?|comprobantes?", "BOLETAS", "muéstrame la boleta " + boleta + "\n  imprime el comprobante " + boleta + "\n  dame la boleta número " + boleta},
            {"informe|informes|diagnostico|diagnostica|diagnosticar|resumen|estado", "INFORMES Y DIAGNÓSTICO (sin internet)", "diagnostica el stock\n  qué debo reponer\n  informe de ventas\n  informe de clientes\n  informe general"},
            {"fila|cola|esperando|atender", "FILA DE CLIENTES", "quién sigue en la fila\n  cuántos clientes hay esperando\n  a quién atiendo ahora"},
        };
        StringBuilder sb = new StringBuilder();
        int mostrados = 0;
        for (String[] t : temas) if (tiene(norm, t[0])) { sb.append(bloque(t)); mostrados++; }
        if (mostrados == 0) {
            sb.append("Puede preguntarme estas cosas (escriba la frase tal cual o con sus palabras):\n");
            for (String[] t : temas) sb.append(bloque(t));
            sb.append("\nTambién puede pedir ejemplos de un tema, por ejemplo: \"ejemplos de precios\" o \"ejemplos de reponer stock\".");
        }
        return sb.toString().trim();
    }

    private static String bloque(String[] t) { return "\n" + t[1] + ":\n  " + t[2] + "\n"; }

    /** Primera palabra significativa del nombre del producto en minúscula ("Leche Gloria 400g" -> "leche"). */
    private static String palabra(Producto p) {
        for (String t : normalizar(p.getNombre()).split("[^a-z]+")) if (t.length() > 2) return t;
        return normalizar(p.getNombre());
    }

    // ================= EJECUCIÓN SOBRE LA TIENDA =================

    private String ejecutar(String intencion, String texto, Confirmador confirmador) {
        String norm = normalizar(texto);
        switch (intencion) {
            case "consultar_precio": return precio(norm);
            case "consultar_stock": return stock(norm);
            case "stock_bajo": return stockBajo(texto);
            case "reponer_stock": return reponer(norm, texto, confirmador);
            case "reporte_ventas": return reporte();
            case "historial_cliente": return historialCliente(texto);
            case "emitir_boleta": return boleta(texto);
            case "ver_fila": return fila();
            default:
                return "Eso queda fuera de lo que puedo hacer en la tienda. Escriba \"ejemplos\" para ver todo lo que puede preguntarme.";
        }
    }

    private String precio(String norm) {
        Producto[] ps = encontrar(norm);
        if (ps.length == 0) return noEncontrado();
        if (ps.length == 1) return String.format("%s (%s) cuesta S/ %.2f.", ps[0].getNombre(), ps[0].getId(), ps[0].getPrecio());
        StringBuilder sb = new StringBuilder("Encontré " + ps.length + " productos:\n");
        for (Producto p : ps) sb.append(String.format("  - %s (%s): S/ %.2f%n", p.getNombre(), p.getId(), p.getPrecio()));
        return sb.toString().trim();
    }

    private String stock(String norm) {
        Producto[] ps = encontrar(norm);
        if (ps.length == 0) return noEncontrado();
        if (ps.length == 1) return stockDe(ps[0]);
        StringBuilder sb = new StringBuilder("Encontré " + ps.length + " productos:\n");
        for (Producto p : ps) sb.append("  - ").append(stockDe(p)).append('\n');
        return sb.toString().trim();
    }

    private static String stockDe(Producto p) {
        if (p.getStock() == 0) return p.getNombre() + " (" + p.getId() + "): no quedan unidades (AGOTADO).";
        return p.getNombre() + " (" + p.getId() + "): quedan " + p.getStock() + " unidades"
                + (p.getStock() <= UMBRAL_STOCK_BAJO ? " (stock bajo)." : ".");
    }

    private String stockBajo(String texto) {
        Integer n = primerNumero(texto);
        int umbral = n == null ? UMBRAL_STOCK_BAJO : n;
        Producto[] bajos = tienda.stockBajo(umbral);
        if (bajos.length == 0) return "Ningún producto tiene " + umbral + " unidades o menos.";
        StringBuilder sb = new StringBuilder("Productos con " + umbral + " unidades o menos:\n");
        for (Producto p : bajos) sb.append(String.format("  %s - %s: %d u.%n", p.getId(), p.getNombre(), p.getStock()));
        return sb.toString().trim();
    }

    private String reponer(String norm, String texto, Confirmador confirmador) {
        Producto[] ps = encontrar(norm);
        if (ps.length == 0) return noEncontrado();
        if (ps.length > 1) return "Hay varios productos que coinciden (" + nombres(ps) + "). Indique cuál reponer, por ejemplo con su nombre completo.";
        Integer cantidad = primerNumero(texto);
        if (cantidad == null || cantidad <= 0) return "No entendí la cantidad. Ejemplo: \"agrega 20 unidades de " + ps[0].getNombre() + "\".";
        Producto p = ps[0];
        String pregunta = "¿Agregar " + cantidad + " unidades a " + p.getNombre() + " (" + p.getId() + ")? Stock actual: " + p.getStock();
        if (confirmador != null && !confirmador.confirmar(pregunta)) return "Operación cancelada. No se modificó el stock.";
        String error = tienda.reponerStock(p.getId(), cantidad);
        if (error != null) return error;
        return "Listo. " + p.getNombre() + " ahora tiene " + p.getStock() + " unidades (se puede revertir con Deshacer).";
    }

    private String reporte() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Ventas registradas: %d (anuladas: %d)%n", tienda.cantidadVentas(), tienda.cantidadAnuladas()));
        sb.append(String.format("Total vendido: S/ %.2f%n", tienda.totalVendido()));
        String top = tienda.productoMasVendido();
        sb.append("Producto más vendido: ").append(top == null ? "todavía no hay ventas" : top).append('\n');
        sb.append(String.format("Valor del inventario: S/ %.2f", tienda.valorInventario()));
        return sb.toString();
    }

    private String historialCliente(String texto) {
        Matcher m = DNI.matcher(texto);
        if (!m.find()) return "Necesito el DNI (8 dígitos) del cliente. Ejemplo: \"historial del dni 45871236\".";
        String dni = m.group();
        ClienteRegistrado c = tienda.buscarClientePorDni(dni);
        if (c == null) return "No hay ningún cliente registrado con DNI " + dni + ".";
        Venta[] vs = tienda.ventasDeCliente(dni);
        StringBuilder sb = new StringBuilder("Cliente: " + c.getNombre() + " (DNI " + dni + ")\n");
        if (vs.length == 0) return sb.append("Todavía no tiene compras.").toString();
        for (Venta v : vs) sb.append(String.format("  Boleta N° %03d  %s  S/ %.2f%s%n", Boleta.numero(v), v.fechaTexto(), v.getTotal(),
                v.isAnulada() ? "  (ANULADA)" : ""));
        sb.append(String.format("Compras válidas: %d  |  Total gastado: S/ %.2f", tienda.comprasValidasDeCliente(dni), tienda.totalGastadoPorCliente(dni)));
        return sb.toString();
    }

    private String boleta(String texto) {
        String sinDni = DNI.matcher(texto).replaceAll(" ");
        Integer n = primerNumero(sinDni);
        if (n == null) return "Indique el número de la boleta. Ejemplo: \"muéstrame la boleta 3\".";
        String b = tienda.emitirBoleta(String.valueOf(n));
        return b == null ? "No existe la boleta N° " + n + "." : b;
    }

    private String fila() {
        Cliente[] fila = tienda.clientesEnCola();
        if (fila.length == 0) return "No hay clientes esperando.";
        StringBuilder sb = new StringBuilder("Clientes en la fila: " + fila.length + "\n");
        for (int i = 0; i < fila.length; i++) {
            sb.append(String.format("  %d. %s -> %s (S/ %.2f)%n", i + 1, fila[i].getNombre(), tienda.descripcionPedido(fila[i]), tienda.totalPedido(fila[i])));
        }
        sb.append("Sigue: ").append(fila[0].getNombre());
        return sb.toString();
    }

    // ================= EXTRACCIÓN DE DATOS =================

    private String noEncontrado() {
        return "No encontré ese producto en el inventario. Productos: " + nombres(tienda.listar());
    }

    private static String nombres(Producto[] ps) {
        if (ps.length == 0) return "(inventario vacío)";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ps.length; i++) sb.append(i > 0 ? ", " : "").append(ps[i].getNombre());
        return sb.toString();
    }

    private static Integer primerNumero(String texto) {
        Matcher m = NUMERO.matcher(DNI.matcher(texto).replaceAll(" "));
        return m.find() ? Integer.valueOf(m.group()) : null;
    }

    /** Productos cuyo nombre comparte más palabras con la consulta (empates: se devuelven todos, máx. 5). */
    private Producto[] encontrar(String norm) {
        String[] texto = tokens(norm);
        Producto[] todos = tienda.listar();
        int[] puntos = new int[todos.length];
        int mejor = 0;
        for (int i = 0; i < todos.length; i++) {
            for (String t : tokens(normalizar(todos[i].getNombre()))) {
                if (t.length() < 2 || t.matches(".*\\d.*") || PARADAS.contains(" " + t + " ")) continue;
                for (String u : texto) if (parecidas(u, t)) { puntos[i]++; break; }
            }
            if (puntos[i] > mejor) mejor = puntos[i];
        }
        if (mejor == 0) return new Producto[0];
        Producto[] res = new Producto[5];
        int n = 0;
        for (int i = 0; i < todos.length && n < 5; i++) if (puntos[i] == mejor) res[n++] = todos[i];
        Producto[] ajustado = new Producto[n];
        for (int i = 0; i < n; i++) ajustado[i] = res[i];
        return ajustado;
    }

    /** Igual o casi igual (errores de tipeo): "lece"~"leche", "arros"~"arroz". */
    private static boolean parecidas(String a, String b) {
        if (a.equals(b)) return true;
        int min = Math.min(a.length(), b.length());
        if (min < 4 || a.charAt(0) != b.charAt(0) || Math.abs(a.length() - b.length()) > 2) return false;
        return distancia(a, b) <= (min >= 8 ? 2 : 1);
    }

    private static int distancia(String a, String b) {
        int[] prev = new int[b.length() + 1], act = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            act[0] = i;
            for (int j = 1; j <= b.length(); j++)
                act[j] = Math.min(Math.min(act[j - 1] + 1, prev[j] + 1), prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = prev; prev = act; act = t;
        }
        return prev[b.length()];
    }

    private static String[] tokens(String s) {
        String[] bruto = s.split("[^a-z0-9]+");
        for (int i = 0; i < bruto.length; i++) bruto[i] = raiz(bruto[i]);
        return bruto;
    }

    /** Quita plurales simples: manzanas -> manzana, limones -> limon. */
    private static String raiz(String t) {
        if (t.length() > 4 && t.endsWith("nes")) return t.substring(0, t.length() - 2);
        if (t.length() > 3 && t.endsWith("s")) return t.substring(0, t.length() - 1);
        return t;
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }
}
