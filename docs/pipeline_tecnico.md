# Pipeline técnico: estructuras y algoritmos

Todas las estructuras y algoritmos están implementados a mano (sin `java.util.Collections`).
Los costos son para *n* elementos; *k* es la cantidad de productos de un pedido.

![Pipeline técnico de ComercioVentas en 5 etapas](img/pipeline_5_etapas.png)

![Estructuras y algoritmos de ComercioVentas](img/pipeline_tecnico.png)

## Estructuras de datos

Ruta base: `src/main/java/com/comercioventas/app/estructuras/`

| Estructura | Archivo | Uso en la tienda | Métodos clave y costo |
|---|---|---|---|
| Cola (FIFO) | `cola/Cola.java` | Fila de clientes | `encolar()` O(1) · `desencolar()` O(1) · `verFrente()` O(1) |
| Árbol AVL | `arbol/ArbolAVL.java` | Índice de productos por ID y de clientes por DNI | `insertar()` · `buscar()` · `eliminar()` O(log n) · `enOrden()` O(n); se balancea con `balancear()`, `rotarIzquierda()` y `rotarDerecha()` |
| Lista doble circular | `lista/ListaDobleCircular.java` | Productos y ventas | `insertarFinal()` O(1) · `buscar()` O(n) · `eliminar()` O(n) · `toArrayInverso()` O(n) |
| Pila (LIFO) | `pila/Pila.java` | Historial para Deshacer / Rehacer | `apilar()` O(1) · `desapilar()` O(1) · `verCima()` O(1) |
| Arreglos | `Arreglos.java` | Utilidades de apoyo | `crear()` · `agregar()` · `quitar()` O(n) |

## Algoritmos

| Algoritmo | Archivo | Métodos | Costo |
|---|---|---|---|
| Ordenamiento | `algoritmos/Ordenamiento.java` | `burbuja()` | O(n²) |
| | | `insercion()` | O(n²) |
| | | `quickSort()` (recursivo, usa `particion()`) | O(n log n) promedio · O(n²) peor caso |
| Búsqueda | `algoritmos/Busqueda.java` | `secuencial()` | O(n) |
| | | `binaria()` (recursiva, arreglo ordenado) | O(log n) |
| | `estructuras/arbol/ArbolAVL.java` | `buscar()` | O(log n) |
| Recursividad | `ServicioTienda.java` | `valorInventario()` con `sumarValor()` | O(n) |

Orden de los datos: ID, nombre, precio o stock (`Criterio`); búsqueda por ID, nombre o DNI (`Filtro`, `Clave`).

## Cómo trabajan juntos: `ServicioTienda.atenderSiguiente()`

| Paso | Operación | Costo |
|---|---|---|
| 1 | `Cola.desencolar()` saca al cliente de la fila | O(1) |
| 2 | `ArbolAVL.buscar()` encuentra cada producto del pedido por ID | O(log n) por producto |
| 3 | Valida el stock de todos los productos; si falta alguno no vende nada (todo o nada) | O(k) |
| 4 | `ListaDobleCircular.insertarFinal()` guarda la venta | O(1) |
| 5 | `Pila.apilar()` registra la acción para poder deshacerla | O(1) |

Diagrama de flujo completo en [diagrama_flujo.md](diagrama_flujo.md).
