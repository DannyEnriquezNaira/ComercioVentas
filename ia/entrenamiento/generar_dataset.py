# -*- coding: utf-8 -*-
"""Genera el dataset 'tienda' (train/valid/test) para clasificar solicitudes del asistente de ComercioVentas.
Las particiones se separan POR PLANTILLA: valid y test usan formas de redactar que train nunca vio.
La clase 'otro' (fuera de la tienda) sale de MASSIVE es-ES (CC BY 4.0) incluido en TransformerDS_Java."""
import csv, random, sys, os, unicodedata
random.seed(2026)
MASSIVE = sys.argv[1]; SALIDA = sys.argv[2]
os.makedirs(SALIDA, exist_ok=True)

PRODUCTOS = ["leche","yogurt","queso fresco","mantequilla","pollo","carne molida","jamón","salchicha","arroz","azúcar",
 "fideos","aceite","atún","lentejas","harina","sal","gaseosa","agua mineral","jugo de naranja","cerveza","detergente",
 "lejía","jabón","papel higiénico","galletas","papas fritas","chocolate","manzanas","plátanos","tomate","cebolla","papa",
 "pan francés","pan integral","keke","café","avena","leche evaporada","mermelada","shampoo","esponja","cereal","huevos",
 "limón","zanahoria","chifles","gaseosa de litro","queso edam","pescado","menestras","aceitunas"]
ARTICULOS = ["","","","el ","la ","los ","las ","un ","una "]
P = lambda: random.choice(ARTICULOS) + random.choice(PRODUCTOS)
def sin_tildes(t): return unicodedata.normalize("NFD", t).encode("ascii","ignore").decode() if False else "".join(c for c in unicodedata.normalize("NFD", t) if unicodedata.category(c) != "Mn")
def dni(): return str(random.randint(10000000, 79999999))
def num(a=2, b=60): return str(random.randint(a, b))

# {p}=producto  {n}=número  {d}=DNI
T = {
"consultar_precio": [
 "cuánto cuesta {p}","cuál es el precio de {p}","a cuánto está {p}","dime el precio de {p}","qué precio tiene {p}",
 "cuánto vale {p}","precio de {p}","a cómo vendemos {p}","cuánto hay que pagar por {p}","necesito saber el costo de {p}",
 "cuánto sale {p}","me dices cuánto cuesta {p}","quiero ver el precio de {p}","en cuánto vendemos {p}","cuál es el valor de {p}",
 "cuánto te cobro por {p}","cuánto es {p}","me puedes decir el precio de {p}","cuánto está {p} hoy","dame el costo de {p}",
 "qué cuesta {p}","a qué precio se vende {p}","cuánto cobramos por {p}","indícame el precio de {p}"],
"consultar_stock": [
 "cuántas unidades de {p} quedan","cuánto stock hay de {p}","tenemos {p} en inventario","queda {p}","hay {p} disponible",
 "cuántos {p} tenemos","revisa el stock de {p}","cuántas unidades hay de {p}","me dices el stock de {p}","verifica si hay {p}",
 "cuánto inventario tengo de {p}","todavía tenemos {p}","qué cantidad de {p} hay","consulta existencias de {p}","aún queda {p}",
 "cuántas unidades tengo de {p}","hay suficiente {p}","dime cuánto hay de {p}","cuál es el stock actual de {p}","tenemos disponibilidad de {p}",
 "cuántos quedan de {p}","necesito saber el stock de {p}","me quedan {p}","fíjate si hay {p}"],
"stock_bajo": [
 "qué productos se están acabando","muéstrame los productos con poco stock","qué se está agotando","productos con stock bajo",
 "qué necesito reponer pronto","lista lo que casi no queda","qué productos tienen pocas unidades","dime qué se acaba",
 "qué artículos están por agotarse","hay algo con stock crítico","qué falta reponer","enséñame lo que está por terminarse",
 "cuáles productos están bajos de inventario","qué cosas tengo que comprar a los proveedores","productos próximos a agotarse",
 "dame la lista de productos por reponer","qué está escaso en la tienda","hay productos con menos de {n} unidades",
 "muestra el stock bajo","qué se terminó o casi","qué tengo que reabastecer","cuáles están por debajo de {n} unidades",
 "avísame qué se está agotando","qué productos andan flojos de stock"],
"reponer_stock": [
 "agrega {n} unidades de {p}","repón {n} de {p}","suma {n} unidades de {p} al inventario","llegaron {n} de {p}","ingresa {n} unidades de {p}",
 "añade {n} {p} al stock","registra una reposición de {n} unidades de {p}","recibí {n} unidades de {p}","aumenta el stock de {p} en {n}",
 "repone {p} con {n} unidades","carga {n} unidades más de {p}","llegó mercadería: {n} de {p}","anota el ingreso de {n} de {p}",
 "pon {n} más de {p} en el inventario","incrementa {p} en {n} unidades","el proveedor trajo {n} unidades de {p}","actualiza el stock de {p} sumando {n}",
 "necesito reponer {n} unidades de {p}","ingresó un pedido de {n} {p}","agrega al almacén {n} de {p}","súmale {n} a {p}",
 "recepción de {n} unidades de {p}","guarda {n} unidades nuevas de {p}","repón el stock de {p} con {n}"],
"reporte_ventas": [
 "cuánto hemos vendido","cuál es el total de ventas","qué producto se vende más","dame el reporte de ventas","cuánto dinero hemos ganado",
 "cuántas ventas llevamos","cuál es el producto más vendido","muéstrame el resumen de ventas","cómo va la caja hoy","total vendido hasta ahora",
 "cuánto se ha facturado","quiero ver las ventas del día","cuántas boletas hemos emitido","qué es lo que más sale","dime el monto total de ventas",
 "estadísticas de ventas","cuánto llevamos recaudado","cuál es el artículo estrella de la tienda","genera el reporte de ventas","cuánto vendimos en total",
 "cuántas boletas anuladas hay","balance de ventas por favor","cómo van las ventas","dime los ingresos de la tienda"],
"historial_cliente": [
 "qué compró el cliente con dni {d}","historial de compras del dni {d}","muéstrame las compras del cliente {d}","cuánto ha gastado el dni {d}",
 "busca el historial del cliente {d}","qué ha comprado el dni {d}","compras anteriores del cliente con dni {d}","dame las boletas del dni {d}",
 "revisa lo que compró el documento {d}","consulta el historial del cliente {d}","cuántas compras tiene el dni {d}","ver movimientos del cliente {d}",
 "cuánto lleva gastado el cliente {d}","necesito el historial de {d}","qué llevó el cliente con documento {d}","lista las compras del dni {d}",
 "pasa el historial del cliente de dni {d}","busca al cliente {d} y sus compras","cuál es el gasto total del dni {d}","dime quién es el dni {d} y qué compró",
 "enséñame las compras de {d}","trae el historial del documento {d}","qué boletas tiene el cliente {d}","consulta compras del dni {d}"],
"emitir_boleta": [
 "emite la boleta {n}","muéstrame la boleta número {n}","imprime la boleta {n}","quiero ver la boleta {n}","genera la boleta de la venta {n}",
 "saca la boleta {n}","dame la boleta {n}","abre la boleta {n}","necesito la boleta número {n}","emitir boleta de la venta {n}",
 "ver el comprobante {n}","muestra el detalle de la boleta {n}","imprime el comprobante de la venta {n}","pásame la boleta {n} por favor","busca la boleta {n}",
 "genera el comprobante {n}","quiero la boleta de la venta número {n}","dame el detalle de la venta {n}","visualiza la boleta {n}","extrae la boleta {n}",
 "hazme la boleta {n}","lo de la boleta {n}, muéstramelo","comprobante de la venta {n}","revisa la boleta {n}"],
"ver_fila": [
 "quién sigue en la fila","cuántos clientes hay esperando","muéstrame la fila de clientes","a quién atiendo ahora","hay clientes en cola",
 "quién es el siguiente cliente","cuántas personas faltan por atender","ver la cola de atención","cuál es el próximo cliente","lista a los clientes que esperan",
 "cuánta gente hay en la fila","qué clientes quedan por atender","quién está primero en la fila","hay alguien esperando","enséñame los pedidos pendientes",
 "cuántos pedidos hay en espera","dime a quién le toca","clientes pendientes de atención","cuál es el turno que sigue","revisa la fila de atención",
 "cuántos faltan","muestra los clientes en espera","quién está esperando para pagar","a quién le toca ahora"],
}

EXTRA = {
"stock_bajo": ["qué productos están por acabarse en la tienda","dime qué artículos tienen pocas unidades","cuáles productos se agotaron","necesito la lista de productos a reponer",
 "muéstrame los artículos con inventario bajo","qué mercadería se está terminando","hay productos casi sin stock","qué debo pedir al proveedor","revisa qué se está acabando en el almacén",
 "productos que ya casi no tengo","enséñame el inventario crítico","cuáles productos tienen menos de {n} unidades en stock"],
"ver_fila": ["cuántos clientes hay en la fila de atención","muéstrame quién espera en la cola","dime cuántos clientes faltan atender","qué clientes están esperando en la fila",
 "hay gente esperando para ser atendida","quién es el próximo en la cola de clientes","revisa los clientes en espera","a qué cliente atiendo después",
 "cuántos pedidos están pendientes en la fila","lista la cola de clientes pendientes","quién va después en la fila","clientes que faltan por atender en la tienda"],
"consultar_precio": ["cuánto cuesta el {p} en la tienda","dime a cuánto vendemos el {p}","necesito el precio del {p} para un cliente","cuál es el precio actual de {p}",
 "qué precio le pongo a {p}","me das el precio de venta de {p}","cuánto debo cobrar por {p}","cuál es el costo de una unidad de {p}","a cuánto sale la unidad de {p}",
 "indica cuánto cuesta {p}","quiero saber a cuánto está el {p}","cuál es el precio unitario de {p}"],
"consultar_stock": ["cuántas unidades de {p} tenemos en el almacén","dime si queda {p} en la tienda","cuánto hay en inventario de {p}","necesito saber cuántos {p} nos quedan",
 "revisa cuántas unidades quedan de {p}","dime la existencia de {p}","hay stock de {p} para vender","cuántos {p} hay en el estante","cuánto me queda de {p}",
 "consulta cuánto tenemos de {p}","queda algo de {p}","cuántas unidades disponibles hay de {p}"],
}
for k, v in EXTRA.items(): T[k] = T[k] + v

EXTRA2 = {
"consultar_precio": ["cuánto está {p}","a cuánto el {p}","precio {p}","{p} cuánto cuesta","cuánto cuestan {p}","a cuánto la unidad de {p}","cuánto es {p}","dime cuánto está {p}",
 "cuánto sale {p} ahora","en cuánto está {p}","a cuánto me vendes {p}","cuánto cobran por {p}","cuál es el precio de venta de {p}","me das el precio de {p}","cuánto cuesta {p} hoy"],
"consultar_stock": ["{p} cuántos hay","cuántas {p} quedan","cuánto hay de {p}","hay {p}","tenemos {p}","cuánto stock tiene {p}","stock de {p}","cuántas unidades de {p} tenemos disponibles",
 "queda {p} en el almacén","dime las unidades que quedan de {p}","revisa existencias de {p}","cuántos de {p} quedan","me quedan unidades de {p}","cuántas {p} nos quedan","hay existencias de {p}"],
"stock_bajo": ["qué se está acabando","stock bajo","qué falta","productos agotados","qué ya casi no hay","qué productos faltan reponer","qué está por agotarse","productos con poca existencia",
 "qué hay que reponer","dime qué productos se acaban","qué productos faltan","cuáles se están agotando"],
"emitir_boleta": ["boleta {n}","comprobante {n}","dame la boleta número {n}","quiero la boleta {n}","imprime boleta {n}","ver boleta {n}"],
"historial_cliente": ["historial {d}","compras del dni {d}","qué compró {d}","cliente {d}","ver dni {d}","gasto del dni {d}"],
"reporte_ventas": ["ventas totales","total de ventas","cuánto se ha vendido hoy","qué es lo más vendido","reporte","cuánto dinero tenemos","ventas del día","resumen de ventas"],
"ver_fila": ["siguiente cliente","fila","cola de clientes","hay clientes","quién sigue","quién espera","cuántos clientes esperan"],
}
for k, v in EXTRA2.items(): T[k] = T[k] + v

PREFIJOS = ["","","","por favor ","oye ","disculpa ","hola ","ayúdame, ","necesito que "]
SUFIJOS  = ["","","",""," por favor"," gracias"," rápido"," ahora"]

def llenar(t):
    s = t.replace("{p}", P()).replace("{n}", num()).replace("{d}", dni())
    return (random.choice(PREFIJOS) + s + random.choice(SUFIJOS)).strip()

filas = {"train": [], "valid": [], "test": []}
vistos = set()
def agregar(part, texto, et):
    texto = sin_tildes(texto)
    k = texto.lower()
    if k in vistos: return False
    vistos.add(k); filas[part].append((texto, et)); return True

for et, plantillas in T.items():
    pl = plantillas[:]; random.shuffle(pl)
    k = len(pl); a = int(k*0.7); b = int(k*0.85)
    tr, va, te = pl[:a], pl[a:b], pl[b:]
    for part, lista, objetivo in (("train", tr, 130), ("valid", va, 40), ("test", te, 48)):
        n = 0; intentos = 0
        while n < objetivo and intentos < 20000:
            intentos += 1
            if agregar(part, llenar(random.choice(lista)), et): n += 1

# clase 'otro' desde MASSIVE es-ES (particiones originales)
for part, nombre, objetivo in (("train","train.csv",130), ("valid","valid.csv",40), ("test","test.csv",48)):
    with open(os.path.join(MASSIVE, nombre), encoding="utf-8", newline="") as f:
        textos = [r["texto"] for r in csv.DictReader(f)]
    random.shuffle(textos); n = 0
    for t in textos:
        if n >= objetivo: break
        if agregar(part, t, "otro"): n += 1

for part, datos in filas.items():
    random.shuffle(datos)
    with open(os.path.join(SALIDA, part + ".csv"), "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f, lineterminator="\n"); w.writerow(["id","texto","etiqueta"])
        for i, (t, e) in enumerate(datos, 1):
            w.writerow([f"t-{part[:2]}-{i:04d}", t, e])
    print(part, len(datos))
# corpus de preentrenamiento: SOLO train de la tienda + corpus MASSIVE sin etiquetas
with open(os.path.join(SALIDA, "pretrain.txt"), "w", encoding="utf-8") as f:
    for t, _ in filas["train"]: f.write(t.replace("\n"," ") + "\n")
    with open(os.path.join(MASSIVE, "pretrain.txt"), encoding="utf-8") as g:
        for linea in g: f.write(sin_tildes(linea))
