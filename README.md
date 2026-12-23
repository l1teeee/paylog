# paylog

Registro privado de pagos con Google Wallet para Android. Todo queda en el teléfono.

## Qué hace

- Lee la notificación que Google Wallet muestra al pagar y guarda comercio, monto, moneda y tarjeta.
- Avisa de cada pago guardado; al tocar el aviso se abre un voucher con forma de ticket de compra.
- Resume el gasto por periodo, con gráfica y comparación con el periodo anterior.
- Muestra el total de cada mes, por tarjeta y por comercio.
- Detecta pagos recurrentes y permite programar suscripciones que Wallet no avisa.
- Deja en Pendientes lo que no pudo leer o parece repetido, para que tú decidas.
- Permite agregar, editar, borrar y buscar pagos, y exportarlos a CSV.

## Privacidad

No pide permiso de internet, así que ningún dato puede salir del teléfono por la app. Solo revisa notificaciones de Google Wallet y de los Servicios de Google Play, e ignora las demás. Las copias de seguridad de Android están desactivadas. El CSV se crea solo cuando tú lo pides. Desde Ajustes se puede borrar todo.

## Limitaciones

Google Wallet no ofrece una API de historial, así que solo se registran los pagos hechos después de instalar la app. El formato de los avisos cambia según el país, el idioma y el banco, y el lector de avisos todavía es provisional. El aviso trae el nombre del comercio, no su dirección. Los montos en monedas distintas no se suman entre sí.

## Requisitos

Android 10 o superior con Google Wallet. Para compilar: JDK 21 y Android SDK con la plataforma 37.2.

## Compilar e instalar

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

La versión release se firma con la clave de depuración de tu equipo, pensada para uso personal y no para Google Play.

1. Abre paylog y toca "Dar acceso".
2. Activa el acceso a notificaciones para paylog.
3. Si Android lo bloquea, abre la información de la app, toca el menú de arriba y elige "Permitir ajustes restringidos".
4. Acepta el permiso de notificaciones para recibir los avisos.

## Tecnología

Kotlin, Jetpack Compose y Material 3, Room, DataStore, sin librerías de gráficas.

Paquetes en `app/src/main/java/com/personal/paylog/`:

| Paquete | Contenido |
| --- | --- |
| `domain` | Reglas en Kotlin puro: dinero, lectura de avisos, resúmenes, recurrentes |
| `data` | Base de datos, captura de notificaciones, ajustes, CSV |
| `alerts` | Avisos propios y revisión periódica de recurrentes |
| `ui` | Pantallas en Compose y sus ViewModels |

Proyecto personal, sin relación con Google. Google Wallet es una marca de Google LLC.
