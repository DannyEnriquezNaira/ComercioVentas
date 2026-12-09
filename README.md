# ComercioVentas
![Ejecución](https://github.com/DannyEnriquezNaira/ComercioVentas/actions/workflows/ejecutar.yml/badge.svg)

**Simulación Algorítmica de Procesos Empresariales en Java — Comercio / Ventas (Tienda)**

| | |
|---|---|
| Facultad | Ingeniería |
| Carrera | Sistemas e Informática |
| Curso | Algoritmos y Estructuras de Datos |
| Docente | Romulo Walter Condori Bustincio |
| Sede / Año | Arequipa · 2026 |
| Integrantes | *Juan Miguel Tito Valdivia U24201402 - https://github.com/T1T0-1*<br>*Marlee Lucero Romero Pequeña U24212982 - https://github.com/Marlee-06*<br>*Julio Cesar Cardenas Quispe U24222988 - https://github.com/juliocq21*<br>*Danny Milagros Enriquez Naira U22203509 - https://github.com/DannyEnriquezNaira*|

## Descripción de la solución implementada
ComercioVentas es un sistema de gestión para tiendas que integra en una sola aplicación el control del inventario, la atención de clientes y el registro de ventas.

La solución permite administrar los productos, organizar a los clientes por orden de llegada, generar boletas y consultar el historial de compras. El usuario puede trabajar desde un menú de consola o un dashboard con ventanas, y la información se conserva entre ejecuciones.

Además, incorpora un asistente con inteligencia artificial que permite realizar consultas y operaciones escribiendo en lenguaje natural.

## Objetivo del proyecto

### Objetivo general
Optimizar la gestión de una tienda mediante un sistema que integre el control de productos, la atención de clientes y las ventas, facilitando el trabajo diario y el acceso a la información.

### Objetivos específicos
- Organizar el inventario para mantener un control adecuado de los productos.
- Agilizar la atención de los clientes y el registro de las ventas.
- Facilitar la consulta del historial de compras.
- Aplicar estructuras de datos y algoritmos para gestionar la información de manera eficiente.
- Incorporar inteligencia artificial para simplificar la interacción con el sistema.
  
## Cómo ejecutar

Requisito: **JDK 17 o superior**. Ejecutar siempre desde la carpeta raíz del proyecto (usa `ia/` y crea `tienda_datos.xml` ahí).

| Entorno | Comando |
|---|---|
| Windows | doble clic en `ejecutar.bat` |
| Linux / macOS | `./ejecutar.sh` |
| NetBeans | abrir la carpeta como proyecto Maven y ejecutar `com.comercioventas.app.Main` |
| Github | `bash ejecutar.sh` |

### Ejecutar desde GitHub
1. En el repositorio, presiona **Code > Codespaces > Create codespace on main**.
2. Espera a que cargue y, en la terminal, escribe:

```bash
bash ejecutar.sh
```

En Codespaces se usa el **menú de consola**, porque no tiene entorno gráfico. En una computadora puedes elegir entre consola o ventanas.

Para una demostración rápida, usa la opción 12 del menú o *Sistema > Cargar datos de ejemplo* en las ventanas.

### Ejecutar desde NetBeans
1. Descarga el proyecto con **Code > Download ZIP** y descomprímelo.
2. En NetBeans, selecciona **File > Open Project**.
3. Elige la carpeta del proyecto que contiene `pom.xml` y presiona **Open Project**.
4. Verifica que el proyecto use **JDK 17 o superior**.
5. Presiona **Run Project** (F6). Si pide la clase principal, selecciona `com.comercioventas.app.Main`.
6. Elige trabajar con el **dashboard** (ventanas) o la **consola**. Si eliges consola, escribe las opciones en el panel **Output**.
7. Se abre una a la vez; los datos se comparten por `tienda_datos.xml`.
8. Para una demostración rápida: opción 12 del menú de consola, o *Sistema > Cargar datos de ejemplo* en el dashboard.

## Mapa del repositorio

```
ComercioVentas/
├── README.md                    ← este archivo
├── pom.xml · ejecutar.bat · ejecutar.sh
├── docs/
│   ├── README.md                ← índice de documentación
│   ├── estructuras_y_algoritmos.md
│   ├── pipeline_tecnico.md      ← estructuras y algoritmos: métodos y costos
│   ├── diagrama_flujo.md
│   ├── img/                     ← imágenes de la documentación
│   ├── asistente_ia.md          ← detalle, métricas y reentrenamiento de la IA
├── ia/
│   ├── tienda_modelo.tds        ← modelo entrenado
│   └── entrenamiento/           ← dataset, métricas y script de generación
└── src/main/java/
    ├── com/comercioventas/app/
    │   ├── Main.java            ← punto de entrada
    │   ├── ui/                  ← menú de consola y ventanas
    │   ├── servicios/           ← ServicioTienda (lógica del negocio)
    │   ├── modelo/              ← Producto, Venta, Cliente, Boleta…
    │   ├── estructuras/         ← lista, cola, pila, árbol AVL, arreglos
    │   ├── algoritmos/          ← ordenamiento y búsqueda
    │   ├── persistencia/        ← guardado y carga en XML
    │   └── ia/                  ← AsistenteIA e Informes
    └── utp/transformerds/       ← motor Transformer (IA) del proyecto TransformerDS
```

## Pipeline técnico

![Pipeline técnico de ComercioVentas en 5 etapas](docs/img/pipeline_5_etapas.png)

![Estructuras y algoritmos de ComercioVentas](docs/img/pipeline_tecnico.png)

El primer gráfico muestra las 5 etapas del proyecto con los métodos de estructuras y algoritmos;
el segundo detalla cada estructura y algoritmo con sus métodos y costos (Big O), y cómo trabajan juntos en una venta.
Detalle con archivos en [docs/pipeline_tecnico.md](docs/pipeline_tecnico.md).

## Estructuras y algoritmos

Resumen (detalle y costos en [docs/estructuras_y_algoritmos.md](docs/estructuras_y_algoritmos.md)):

| Estructura / algoritmo | Uso en la tienda |
|---|---|
| Lista doble circular | Productos (orden de ingreso, recorrido adelante/atrás) y ventas |
| Cola (FIFO) | Fila de clientes por atender |
| Pila (LIFO) | Historial para Deshacer / Rehacer |
| Árbol AVL | Índice de productos por ID y directorio de clientes por DNI |
| Ordenamiento | Burbuja, inserción y QuickSort (recursivo) por ID, nombre, precio o stock |
| Búsqueda | Secuencial (por nombre), binaria recursiva (por ID/DNI) y AVL |
| Recursividad | QuickSort, búsqueda binaria, recorrido del AVL, valor total del inventario |

El paquete `utp.transformerds` es el motor de IA (con sus propias estructuras en `alumno/`); la tienda usa las de `com.comercioventas.app.estructuras`.

## Funcionalidades

- **Productos:** ID automático por categoría (`L001`, `C002`…; un ID nunca se reutiliza), 9 categorías, filtro por categoría, no se repite el nombre dentro de una categoría, búsqueda por nombre sin distinguir tildes ni mayúsculas.
- **Pedidos:** un cliente puede pedir varios productos; se genera una venta con todas las líneas. Es todo o nada: si falta stock cuando le toca el turno, no se vende nada y el cliente sale de la fila con el detalle.
- **Boletas (simulación):** número consecutivo por venta, con operación gravada, IGV (18 %) y total. Documento de práctica, sin validez tributaria. Se pueden anular (devuelve el stock; queda en el historial como `ANULADA`).
- **Clientes por DNI:** 8 dígitos, único; el nombre se guarda una sola vez. Historial de compras y total gastado por cliente.
- **Búsqueda avanzada:** por producto (ID con AVL, ID binaria, nombre secuencial) o por DNI de cliente (AVL, binaria, secuencial).
- **Deshacer / Rehacer:** agregar, eliminar, reponer, vender y anular. No se guardan en el XML.
- **Persistencia:** `tienda_datos.xml`. Los XML antiguos se siguen cargando.

## Asistente con IA

Opción 16 de la consola y tarjeta *Asistente con IA* del dashboard. Se escribe en lenguaje natural
(«cuánto cuesta la leche», «agrega 20 unidades de arroz», «historial del dni 45871236») y un modelo
Transformer detecta la intención y ejecuta la operación en la tienda. Reponer stock pide confirmación.
Detalles, métricas y reentrenamiento: [docs/asistente_ia.md](docs/asistente_ia.md).

## Arquitectura y tecnologías utilizadas
El proyecto está organizado en capas:

| Capa | Paquete | Función |
|---|---|---|
| Interfaz | `ui` | Menú de consola y dashboard |
| Lógica de negocio | `servicios` | Operaciones de la tienda |
| Dominio | `modelo` | Producto, Venta, Cliente, Boleta |
| Datos y algoritmos | `estructuras`, `algoritmos` | Estructuras, ordenamiento y búsqueda |
| Persistencia | `persistencia` | Guardado y carga en XML |
| Inteligencia artificial | `ia`, `utp.transformerds` | Asistente con modelo Transformer |

**Tecnologías:** Java (JDK 17+), Maven, XML y GitHub.

## Resultados alcanzados
- Sistema de tienda con dos interfaces (consola y dashboard) que comparten los datos.
- Estructuras y algoritmos propios, sin `java.util.Collections`.
- Control de stock en las ventas, boletas con IGV y anulación con devolución de productos.
- Historial de compras por DNI y opciones de deshacer y rehacer.
- Asistente con IA que ejecuta operaciones a partir de frases en lenguaje natural.

## Contribución de integrantes

| Integrante | Usuario GitHub | Actividades realizadas | Evidencias o commits | Contribución (%) |
|---|---|---|:---:|:---:|
| Juan Miguel Tito Valdivia (U24201402) | [T1T0-1](https://github.com/T1T0-1) | Inventario, categorías, búsqueda y ordenamiento,Asistente con IA | 40/30| 25 % |
| Marlee Lucero Romero Pequeña (U24212982) | [Marlee-06](https://github.com/Marlee-06) | Fila de clientes, ventas, boletas e historial por DNI | 40/30| 25 % |
| Julio Cesar Cardenas Quispe (U24222988) | [juliocq21](https://github.com/juliocq21) | Diseño y funcionalidad de interfaces de consola y ventanas | 40/30| 25 % |
| Danny Milagros Enriquez Naira (U22203509) | [DannyEnriquezNaira](https://github.com/DannyEnriquezNaira) | Guardado en XML , pruebas y documentación | 40/30 | 25 % |
| **Total** | | | **160** | **100 %** |

## Comentario del equipo

Algunos commits de nuestros compañeros no quedaron guardados en el repositorio, por lo que el historial no refleja todo el trabajo de cada integrante.

El código lo desarrollamos en grupo, reuniéndonos en nuestras horas libres para lograr que compilara. Una de las principales dificultades fue que no sabíamos cómo entrenar la IA del proyecto.

## Declaración de uso de inteligencia artificial

El equipo **declara que sí utilizó herramientas de inteligencia artificial** durante el desarrollo del proyecto, **únicamente** en los dos aspectos que se detallan a continuación. El resto del proyecto (estructuras de datos, algoritmos, lógica de la tienda, interfaces, persistencia y documentación) fue desarrollado por el equipo sin uso de IA.

### Herramientas de IA utilizadas

- **Claude (Anthropic)**, asistente conversacional de IA.

### Finalidad de su utilización

1. **Datos de entrenamiento del asistente con IA:** el equipo no sabía cómo preparar los datos con los que debe responder el asistente. La IA se usó para orientar la elaboración de las **tablas de entrenamiento**: frases de ejemplo que un usuario escribiría en la tienda, cada una asociada a la intención que el asistente debe reconocer (consultar precio, consultar stock, reponer stock, ver boletas, etc.).
2. **Ejecución del proyecto desde GitHub:** orientación para que el repositorio pueda ejecutarse correctamente en GitHub Codespaces mediante `bash ejecutar.sh`.

### Componentes, archivos y secciones donde se utilizó

| Finalidad | Archivos / secciones |
|---|---|
| Tablas de datos de entrenamiento | `ia/entrenamiento/datos/train.csv`, `valid.csv`, `test.csv` y `ia/entrenamiento/generar_dataset.py` |
| Ejecución en GitHub | `ejecutar.sh` y la sección "Ejecutar desde GitHub" de este `README.md` |

Con los datos de entrenamiento se entrenó el modelo del asistente (`ia/tienda_modelo.tds`).

### Forma en que se incorporaron, modificaron y validaron los resultados

- **Incorporación:** la IA se usó como guía. El equipo revisó las indicaciones recibidas antes de incorporarlas al repositorio.
- **Modificación:** el equipo adaptó los datos a la tienda (productos, intenciones del asistente y formas de redactar las consultas) y la configuración de ejecución al repositorio.
- **Validación de los datos y del modelo:** los datos se separaron en entrenamiento (1170 filas), validación (360) y prueba (432), de modo que validación y prueba usan formas de redactar que el entrenamiento no vio. En prueba, solo con el modelo, se obtuvo una exactitud de 90.05 % y un macro-F1 de 0.896 (`ia/entrenamiento/metrics.json`). Los datos son sintéticos, lo que se reconoce como limitación.
- **Validación de la ejecución:** se comprobó que el proyecto compila y funciona con el menú de consola en GitHub Codespaces, en NetBeans y con `ejecutar.bat` / `ejecutar.sh`.

### Integrantes responsables

- **Juan Miguel Tito Valdivia (U24201402, [@T1T0-1](https://github.com/T1T0-1)):** responsable del uso de la IA en los datos de entrenamiento del asistente.
- **Danny Milagros Enriquez Naira (U22203509, [@DannyEnriquezNaira](https://github.com/DannyEnriquezNaira)):** responsable del uso de la IA para la ejecución del proyecto desde GitHub.

### Responsabilidad académica

El uso de inteligencia artificial no exime al equipo de comprender, explicar, modificar y sustentar el código presentado. Todos los integrantes pueden explicar el funcionamiento del proyecto, incluido el asistente y los datos con los que fue entrenado.

## Documentación
[Documentación](docs/README.md)

## Repositorio
[ComercioVentas en GitHub](https://github.com/DannyEnriquezNaira/ComercioVentas)

## Video de YouTube
[Ver video](https://youtu.be/pWQPaguBF2E)
