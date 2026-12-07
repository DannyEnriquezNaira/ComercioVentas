# Diagrama de flujo: atención de un cliente y registro de la venta

Corresponde a `ServicioTienda.atenderSiguiente()`. En GitHub el diagrama se muestra solo.

```mermaid
flowchart TD
    A([Inicio: Atender siguiente cliente]) --> B[Desencolar cliente de la fila]
    B --> C{¿Había cliente?}
    C -- No --> D[/Mensaje: no hay clientes en la fila/]
    C -- Sí --> E[Revisar cada producto del pedido]
    E --> F{¿Todos existen y alcanza el stock?}
    F -- No --> G[Retirar al cliente de la fila sin vender nada]
    G --> H[/Mostrar qué productos faltaron/]
    F -- Sí --> I[Descontar stock de cada producto]
    I --> J[Crear la venta con número consecutivo]
    J --> K[Insertar la venta en la lista de ventas]
    K --> L[Apilar la acción en la pila de Deshacer y vaciar Rehacer]
    L --> M[/Mostrar ticket con detalle y total/]
    D --> Z([Fin])
    H --> Z
    M --> Z
```
