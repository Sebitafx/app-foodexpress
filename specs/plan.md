# Plan técnico · FoodExpress
Especificación en spec.md. Dos clientes en español y una sola API. React, TypeScript y Tailwind para web. Kotlin y Compose para Android 8 o posterior con Room y fotos locales. FastAPI con SQLite en DB_PATH sobre el volumen de la demo.

## Contrato HTTP
GET /health comprueba almacenamiento y devuelve status, app, api y release. GET /api/state devuelve products, orders, today y sales. Los importes son enteros en céntimos. POST /api/orders acepta customer, token único de reintento e items con id y qty. POST /api/advance acepta id y status esperado, y avanza un paso. Cada escritura devuelve el estado resultante. 422 indica formato inválido y 409 un conflicto. Los pedidos guardan los importes de la compra y los artículos. Una transacción inmediata serializa las validaciones y el descuento. Los reintentos idénticos con el mismo token no duplican pedidos.

## Entrega
La fábrica verifica el commit privado, prueba React y el emulador, firma la APK, prueba el Docker final y su descarga, publica por ECR y SSM en una EC2 con apagado de una hora y comprueba HTTPS. Requiere un cupo libre y ambos flujos de CI en verde.
