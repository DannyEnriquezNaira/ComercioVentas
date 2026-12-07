# Estructuras y algoritmos

Todas están implementadas a mano (sin `java.util.Collections`).
Los costos son los de cada estructura o algoritmo en su forma estándar, con *n* elementos.

## Estructuras de datos

| Estructura | Archivo | Uso en la tienda | Costos |
|---|---|---|---|
| Lista doble circular | `estructuras/lista/ListaDobleCircular.java` | Productos y ventas | insertar al final O(1) · buscar y eliminar O(n) · recorrer O(n) |
| Cola (FIFO) | `estructuras/cola/Cola.java` | Fila de clientes por atender | encolar, desencolar y ver frente O(1) |
| Pila (LIFO) | `estructuras/pila/Pila.java` | Historial de acciones: Deshacer y Rehacer | apilar, desapilar y ver cima O(1) |
| Árbol AVL | `estructuras/arbol/ArbolAVL.java` | Índice de productos por ID y directorio de clientes por DNI | insertar, buscar y eliminar O(log n) · recorrido en orden O(n) |
| Arreglos | `estructuras/Arreglos.java` | Utilidades para crear, agregar y quitar elementos | agregar y quitar O(n) |

## Algoritmos

| Algoritmo | Archivo | Uso | Costo |
|---|---|---|---|
| Burbuja | `algoritmos/Ordenamiento.java` | Ordenar productos | O(n²) |
| Inserción | `algoritmos/Ordenamiento.java` | Ordenar productos | O(n²) |
| QuickSort (recursivo) | `algoritmos/Ordenamiento.java` | Ordenar productos | O(n log n) promedio · O(n²) peor caso |
| Búsqueda secuencial | `servicios/ServicioTienda.java` | Productos por nombre, clientes por DNI | O(n) |
| Búsqueda binaria (recursiva) | `algoritmos/Busqueda.java` | Productos por ID, clientes por DNI (sobre arreglo ordenado) | O(log n) |
| Búsqueda en AVL | `ArbolAVL.buscar` | Productos por ID, clientes por DNI | O(log n) |
| Suma recursiva | `ServicioTienda.valorInventario` | Valor total del inventario | O(n) |

## Recursividad

QuickSort, búsqueda binaria, recorrido en orden del AVL y valor total del inventario.

## Dos familias de estructuras en el repositorio

- `com.comercioventas.app.estructuras`: las que usa la tienda.
- `utp.transformerds.alumno`: las del motor de IA (lista enlazada, cola, pila, ABB, AVL, arreglo y matriz de confusión) del proyecto TransformerDS.
