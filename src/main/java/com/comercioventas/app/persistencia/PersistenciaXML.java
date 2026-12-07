package com.comercioventas.app.persistencia;

import com.comercioventas.app.modelo.Cliente;
import com.comercioventas.app.modelo.ClienteRegistrado;
import com.comercioventas.app.modelo.ItemPedido;
import com.comercioventas.app.modelo.LineaVenta;
import com.comercioventas.app.modelo.Producto;
import com.comercioventas.app.modelo.Venta;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;

/**
 * Lee y escribe los datos de la tienda (productos, ventas y fila de clientes)
 * en un archivo XML. Trabaja con arreglos; el servicio los convierte desde/hacia
 * las estructuras propias (lista, cola, árbol).
 */
public class PersistenciaXML {
    private final String ruta;

    public PersistenciaXML(String ruta) { this.ruta = ruta; }

    public String getRuta() { return ruta; }
    public boolean existe() { return new File(ruta).exists(); }

    // ================= GUARDAR =================

    public void guardar(Producto[] productos, Venta[] ventas, Cliente[] cola, int[] contadores,
                        ClienteRegistrado[] clientes) throws Exception {
        DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = db.newDocument();
        Element root = doc.createElement("tienda");
        doc.appendChild(root);

        Element ep = doc.createElement("productos");
        for (Producto p : productos) {
            Element n = doc.createElement("producto");
            texto(doc, n, "id", p.getId());
            texto(doc, n, "nombre", p.getNombre());
            texto(doc, n, "categoria", p.getCategoria());
            texto(doc, n, "precio", Double.toString(p.getPrecio()));
            texto(doc, n, "stock", Integer.toString(p.getStock()));
            ep.appendChild(n);
        }
        root.appendChild(ep);

        Element ev = doc.createElement("ventas");
        for (Venta v : ventas) {
            Element n = doc.createElement("venta");
            texto(doc, n, "id", v.getId());
            texto(doc, n, "dni", v.getDni());
            texto(doc, n, "nombreCliente", v.getCliente());
            texto(doc, n, "fecha", Long.toString(v.getFecha()));
            texto(doc, n, "anulada", Boolean.toString(v.isAnulada()));
            Element lineas = doc.createElement("lineas");
            for (LineaVenta l : v.getLineas()) {
                Element ln = doc.createElement("linea");
                texto(doc, ln, "idProducto", l.getIdProducto());
                texto(doc, ln, "nombreProducto", l.getNombreProducto());
                texto(doc, ln, "cantidad", Integer.toString(l.getCantidad()));
                texto(doc, ln, "precioUnitario", Double.toString(l.getPrecioUnitario()));
                lineas.appendChild(ln);
            }
            n.appendChild(lineas);
            ev.appendChild(n);
        }
        root.appendChild(ev);

        Element ec = doc.createElement("cola");
        for (Cliente c : cola) {
            Element n = doc.createElement("turno");
            texto(doc, n, "dni", c.getDni());
            texto(doc, n, "nombre", c.getNombre());
            for (ItemPedido it : c.getItems()) {
                Element in = doc.createElement("item");
                texto(doc, in, "idProducto", it.getIdProducto());
                texto(doc, in, "cantidad", Integer.toString(it.getCantidad()));
                n.appendChild(in);
            }
            ec.appendChild(n);
        }
        root.appendChild(ec);

        // Últimos números entregados por categoría: así un ID nunca se reutiliza, aunque se elimine el producto
        Element eco = doc.createElement("contadores");
        for (int c = 1; c < contadores.length; c++) {
            Element n = doc.createElement("contador");
            texto(doc, n, "categoria", Integer.toString(c));
            texto(doc, n, "valor", Integer.toString(contadores[c]));
            eco.appendChild(n);
        }
        root.appendChild(eco);

        // Directorio de clientes registrados (DNI + nombre y apellido)
        Element ecl = doc.createElement("clientes");
        for (ClienteRegistrado c : clientes) {
            Element n = doc.createElement("cliente");
            texto(doc, n, "dni", c.getDni());
            texto(doc, n, "nombre", c.getNombre());
            ecl.appendChild(n);
        }
        root.appendChild(ecl);

        Transformer tr = TransformerFactory.newInstance().newTransformer();
        tr.setOutputProperty(OutputKeys.INDENT, "yes");
        tr.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        tr.transform(new DOMSource(doc), new StreamResult(new File(ruta)));
    }

    // ================= CARGAR =================

    public Producto[] cargarProductos() throws Exception {
        NodeList nl = items("productos", "producto");
        Producto[] arr = new Producto[nl.getLength()];
        for (int i = 0; i < arr.length; i++) {
            Element e = (Element) nl.item(i);
            arr[i] = new Producto(dato(e, "id"), dato(e, "nombre"), dato(e, "categoria"),
                    Double.parseDouble(dato(e, "precio")), Integer.parseInt(dato(e, "stock")));
        }
        return arr;
    }

    public Venta[] cargarVentas() throws Exception {
        NodeList nl = items("ventas", "venta");
        Venta[] arr = new Venta[nl.getLength()];
        for (int i = 0; i < arr.length; i++) {
            Element e = (Element) nl.item(i);
            NodeList ls = e.getElementsByTagName("linea");
            LineaVenta[] lineas;
            if (ls.getLength() == 0) {
                // formato antiguo: una sola línea escrita directamente en la venta
                lineas = new LineaVenta[]{leerLinea(e)};
            } else {
                lineas = new LineaVenta[ls.getLength()];
                for (int j = 0; j < lineas.length; j++) lineas[j] = leerLinea((Element) ls.item(j));
            }
            arr[i] = new Venta(dato(e, "id"), dato(e, "dni").trim(), dato(e, "nombreCliente"), lineas,
                    Long.parseLong(dato(e, "fecha")));
            arr[i].setAnulada("true".equals(dato(e, "anulada").trim()));
        }
        return arr;
    }

    private LineaVenta leerLinea(Element e) {
        return new LineaVenta(dato(e, "idProducto"), dato(e, "nombreProducto"),
                Integer.parseInt(dato(e, "cantidad")), Double.parseDouble(dato(e, "precioUnitario")));
    }

    public Cliente[] cargarCola() throws Exception {
        NodeList nl = items("cola", "turno");
        Cliente[] arr = new Cliente[nl.getLength()];
        for (int i = 0; i < arr.length; i++) {
            Element e = (Element) nl.item(i);
            NodeList its = e.getElementsByTagName("item");
            ItemPedido[] pedido;
            if (its.getLength() == 0) {
                // formato antiguo: un solo producto escrito directamente en el turno
                pedido = new ItemPedido[]{new ItemPedido(dato(e, "idProducto"), Integer.parseInt(dato(e, "cantidad")))};
            } else {
                pedido = new ItemPedido[its.getLength()];
                for (int j = 0; j < pedido.length; j++) {
                    Element it = (Element) its.item(j);
                    pedido[j] = new ItemPedido(dato(it, "idProducto"), Integer.parseInt(dato(it, "cantidad")));
                }
            }
            arr[i] = new Cliente(dato(e, "dni").trim(), dato(e, "nombre"), pedido);
        }
        return arr;
    }

    /** Clientes registrados. Si el XML es antiguo y no trae la sección, devuelve un arreglo vacío. */
    public ClienteRegistrado[] cargarClientes() throws Exception {
        NodeList nl = items("clientes", "cliente");
        ClienteRegistrado[] arr = new ClienteRegistrado[nl.getLength()];
        for (int i = 0; i < arr.length; i++) {
            Element e = (Element) nl.item(i);
            arr[i] = new ClienteRegistrado(dato(e, "dni").trim(), dato(e, "nombre"));
        }
        return arr;
    }

    /** Contadores por categoría (índice 1..cantidad). Si el XML es antiguo y no los trae, quedan en 0. */
    public int[] cargarContadores(int cantidad) throws Exception {
        int[] r = new int[cantidad + 1];
        NodeList nl = items("contadores", "contador");
        for (int i = 0; i < nl.getLength(); i++) {
            Element e = (Element) nl.item(i);
            try {
                int c = Integer.parseInt(dato(e, "categoria").trim());
                int v = Integer.parseInt(dato(e, "valor").trim());
                if (c >= 1 && c <= cantidad && v > 0) r[c] = v;
            } catch (NumberFormatException ignorado) { }
        }
        return r;
    }

    // ================= AUXILIARES =================

    private NodeList items(String seccion, String item) throws Exception {
        File f = new File(ruta);
        DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = db.parse(f);
        NodeList secciones = doc.getElementsByTagName(seccion);
        if (secciones.getLength() == 0) return doc.createElement("vacio").getChildNodes();
        return ((Element) secciones.item(0)).getElementsByTagName(item);
    }

    private void texto(Document doc, Element padre, String etiqueta, String valor) {
        Element el = doc.createElement(etiqueta);
        el.appendChild(doc.createTextNode(valor == null ? "" : valor));
        padre.appendChild(el);
    }

    private String dato(Element e, String etiqueta) {
        NodeList nl = e.getElementsByTagName(etiqueta);
        if (nl.getLength() == 0) return "";
        Node n = nl.item(0);
        return n.getTextContent();
    }
}
