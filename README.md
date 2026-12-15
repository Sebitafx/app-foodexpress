# FoodExpress

Cafetería de campus con menú fotográfico, carrito, cocina, historial y ventas. Abre Menú, agrega dos Clásicas de la casa y una Gaseosa, usa un alias y confirma S/ 35. En Cocina inicia la preparación y marca la entrega. Comprueba la venta en la pestaña Ventas. Solo se contabilizan entregas del día en Lima. Las existencias se descuentan al confirmar. Una dona agotada permite probar el bloqueo. [Créditos fotográficos](FOTOS.md).

La prueba de aceptación en CI combina Chromium con el emulador. OrderTest registra la compra, bridge.py inicia su preparación en la web, la app confirma la entrega y el navegador valida la venta. En el emulador se usan datos efímeros. La ubicación de la API de entrega se obtiene del directorio de la fábrica.

Aplicación de gestión generada por [Software Factory AI](https://github.com/Sebitafx/software-factory-ai). Su funcionalidad y sus reglas se detallan en la [especificación](specs/spec.md), el [diseño](specs/plan.md) y las [tareas](specs/tasks.md).

## Uso local

```sh
docker build -t app-foodexpress .
docker run --rm -p 127.0.0.1:8080:8000 -v sf-foodexpress:/data app-foodexpress
```

Visita http://127.0.0.1:8080. El volumen conserva SQLite. Usa solo datos de prueba. La demo está abierta y carece de autenticación.

## Pruebas y despliegue

Cada push o pull request ejecuta Ruff, pytest, Vitest, TypeScript, Docker y Playwright en GitHub Actions. El artefacto incluye cobertura del backend, especificación y captura. Para reproducir las pruebas usa Python 3.13, Node 24 y los comandos del [workflow](.github/workflows/qa.yml). Las pruebas de navegador escriben datos en un contenedor desechable.

La publicación se solicita desde el proyecto central con «Despliega foodexpress». La fábrica empaqueta el commit verificado de main en privado, repite los controles y despliega la imagen verificada con permisos OIDC. La EC2 de esta app se detiene a los 60 minutos de cada encendido.

## Android nativo

El módulo android usa Kotlin, Compose y Room con Android 8 o superior. Instala JDK 17, Gradle 8.11.1 y el SDK 35 para desarrollar en local. Ejecuta `adb reverse tcp:8080 tcp:8080` con el contenedor anterior funcionando y luego `gradle -p android installDebug`. La variante debug usa exclusivamente esa API local. La entrega firmada resuelve el servidor con el directorio de la fábrica. Al desconectarse muestra la última copia consultada y bloquea la edición.

El flujo Android ejecuta lint, JUnit y pruebas instrumentadas en un emulador. La fábrica firma en un trabajo separado, verifica la instalación y añade el binario al contenedor. En la web puedes descargarlo, escanear el QR o copiar el enlace para un dispositivo remoto. El enlace de descarga dura lo que dure la sesión.
