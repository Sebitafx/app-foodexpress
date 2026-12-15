# FoodExpress · Especificación funcional
15 de diciembre de 2026 · main · Cafetería universitaria

## Historias y criterios de aceptación
- P1 · Como estudiante quiero buscar en 15 productos fotografiados de cuatro categorías y armar un carrito en PEN. RF1 y RF2. Dos hamburguesas clásicas a S/ 15 y una gaseosa a S/ 5 suman S/ 35. Al borrar una unidad deben cambiar el contador y el total.
- P1 · Como estudiante confirmo con un alias y consulto mi número y estado. RF3. El stock se descuenta una vez al confirmar. Entradas en blanco, líneas repetidas, cantidades no positivas, falta de stock y carrito vacío se rechazan sin cambios.
- P1 · Como encargado veo en la web lo enviado desde Android y paso de Pendiente a En preparación. RF4. El teléfono refleja el cambio al actualizar. Solo se puede avanzar un paso. Una entrega no admite cambios.
- P2 · Como encargado consulto ventas del día e historial en ambos clientes. RF5. La venta sube S/ 35 al entregar el ejemplo y permanece igual al recargar.
- P2 · Como estudiante puedo consultar la última instantánea fechada en Android cuando la EC2 esté apagada. RF6. No se admiten escrituras desconectadas.

## Supuestos
Demo pública de aula con alias ficticios y vistas de estudiante y cocina sin autenticación. Sin cobros, impuestos adicionales ni reparto. La fecha contable es el día de entrega en America/Lima. El historial conserva todos los días. Existencias iniciales finitas sin reposición automática. Las fotos son ilustrativas. Se actualiza por consulta periódica y manual. Carrito local por sesión. El servidor valida los precios de nuevo al confirmar.
