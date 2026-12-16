# Punto de venta e inventario

Aplicacion de escritorio local escrita en Java con Swing y orientada a objetos. Permite:

- Crear productos con precio de venta y umbral de aviso de stock.
- Registrar compras, sumar unidades al inventario y guardar el costo de compra.
- Registrar ventas, descontar unidades disponibles y evitar vender mas de lo que hay.
- Consultar las ventas y compras del dia, y la diferencia entre ambas.
- Ver los movimientos recientes y avisos visibles cuando un producto llega al umbral.
- Guardar automaticamente los productos y movimientos en el equipo.

## Requisitos

Java 8 o posterior. No requiere dependencias externas.

## Compilar y ejecutar

Desde esta carpeta, en PowerShell:

```powershell
javac *.java
java interfazgrafica
```

Los datos se guardan en `.tienda-local\inventario.dat` dentro de la carpeta personal del usuario. La diferencia diaria es ventas registradas menos compras registradas; no incluye otros gastos del negocio.

