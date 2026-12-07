# Asistente con IA · ComercioVentas

El asistente entiende frases en lenguaje natural usando el **Transformer encoder de TransformerDS**
(código en `src/main/java/utp/transformerds`), decide la **intención** y ejecuta la operación real sobre `ServicioTienda`.

```
texto del usuario ──► Transformer (clasifica intención) ──► extracción de datos ──► ServicioTienda
 "agrega 20 de arroz"      reponer_stock 96.7 %            producto=Arroz, cant=20     reponerStock(...)
```

## Cómo usarlo
* **Consola:** opción `16. Asistente con IA`.
* **Dashboard:** tarjeta *Asistente con IA* o menú *Tienda > Asistente con IA*.
* Ejecutar siempre desde la carpeta del proyecto (el modelo se busca en `ia/tienda_modelo.tds`).

Ejemplos: `cuánto cuesta la leche` · `cuántas unidades de arroz quedan` · `qué se está agotando` ·
`agrega 20 unidades de gaseosa` · `cuánto hemos vendido` · `historial del dni 45871236` ·
`muéstrame la boleta 1` · `quién sigue en la fila`

## IA propia, sin conexiones externas
Todo corre dentro del programa: no usa internet, claves de API ni servicios de terceros. El asistente combina:
1. El **Transformer propio** (TransformerDS, entrenado con el dataset de la tienda) que detecta la intención.
2. **Reglas léxicas** que corrigen al modelo cuando la frase trae datos inequívocos (DNI, "boleta N", "precio", "stock"...).
3. **Datos exactos** de `ServicioTienda` para armar la respuesta, más informes y diagnósticos calculados en `Informes.java`.
La búsqueda de productos tolera errores de tipeo ("lece" -> leche) con distancia de Levenshtein.

## Pedir ejemplos
Escriba `ejemplos` (o "ayuda", "qué puedo preguntarte", "hola") y el asistente lista las 8 cosas que puede hacer con frases listas para usar,
armadas con productos y un DNI reales de su tienda. Para un solo tema: `ejemplos de precios`, `ejemplos de reponer stock`, `ejemplos de boletas`...

## Intenciones (9 clases)
`consultar_precio`, `consultar_stock`, `stock_bajo`, `reponer_stock`, `reporte_ventas`,
`historial_cliente`, `emitir_boleta`, `ver_fila` y `otro` (todo lo que no es de la tienda).

## Cómo decide (modelo + reglas)
El Transformer clasifica la frase (el texto se pasa sin tildes, así "cuanto esta la leche" y "cuánto está la leche" son iguales).
Si la frase trae datos o palabras inequívocas (DNI de 8 dígitos, "boleta N", "precio/cuesta" + producto, "stock/quedan" + producto, etc.),
unas reglas corrigen al modelo. Las respuestas muestran **datos exactos de la tienda**, sin porcentajes.
Para ver qué entendió el modelo escriba `/debug` (se activa/desactiva).

## Salvaguardas
* Si ni el modelo (confianza < 60 %) ni las reglas están seguros → no ejecuta nada y pide reformular.
* `reponer_stock` (la única que modifica datos) **pide confirmación** y se puede revertir con Deshacer.

## Entrenamiento (carpeta `ia/entrenamiento/`)
* `generar_dataset.py`: crea `train/valid/test.csv`. Las particiones se separan **por plantilla de frase**:
  valid y test usan formas de redactar que train nunca vio. La clase `otro` sale de MASSIVE es-ES (CC BY 4.0).
* Datos: 1170 train · 360 valid · 432 test.
* Resultado en test: **exactitud 90.05 %**, **macro-F1 0.896** (solo el modelo, sin reglas) (`metrics.json`, `confusion_matrix.csv`).
  Clases más débiles solo con el modelo: `reporte_ventas` (F1 0.64) y `consultar_precio` (0.79); las reglas cubren esos casos.
* Límite: el dataset es sintético (plantillas), así que con frases muy distintas a las de ejemplo el
  modelo puede equivocarse; para mejorarlo agregue plantillas o frases reales y vuelva a entrenar.

Reentrenar (desde la carpeta de TransformerDS_Java, con Java 17+):
```
python generar_dataset.py data/massive-es data/tienda
java -jar transformer-ds.jar preentrenar --corpus data/tienda/pretrain.txt --base modelo_tienda/base.tds --epocas 8 --semilla 2026
java -jar transformer-ds.jar entrenar --datos data/tienda --base modelo_tienda/base.tds --salida resultados/tienda --ds alumno
java -jar transformer-ds.jar evaluar  --datos data/tienda --modelo resultados/tienda/modelo.tds --salida resultados/tienda --ds alumno
```
Luego copie `resultados/tienda/modelo.tds` a `ia/tienda_modelo.tds`.

## Informes y diagnósticos
Escriba: `diagnostica el stock`, `qué debo reponer`, `informe de ventas`, `informe de clientes`, `informe general` o solo `informe` (muestra el menú).
También responde saludos y despedidas (`hola`, `buenas tardes`, `gracias`, `chau`).

## Mapa de archivos: dónde está cada cosa
| Qué | Dónde |
|---|---|
| Cerebro del asistente: flujo, reglas, saludos, ayuda | `src/main/java/com/comercioventas/app/ia/AsistenteIA.java` |
| Informes y diagnósticos (stock, ventas, clientes, general) | `src/main/java/com/comercioventas/app/ia/Informes.java` |
| Motor Transformer (código) | `src/main/java/utp/transformerds/` |
| "Memoria" entrenada del modelo (pesos y vocabulario) | `ia/tienda_modelo.tds` |
| Datos de entrenamiento y métricas | `ia/entrenamiento/` |
| Datos de la tienda (productos, ventas, clientes) | `tienda_datos.xml` (raíz; se crea al guardar con la opción 11) |
| Pantallas del asistente | `ui/MenuConsola.java` (opción 16) y `ui/VentanaAsistente.java` |
