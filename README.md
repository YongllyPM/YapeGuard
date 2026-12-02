# YapeGuard

Aplicación Android de apoyo para usuarios de Yape. Escucha las notificaciones de la app,
guarda un historial de pagos y movimientos y ofrece herramientas de seguridad para el día a
día.

## Funciones

- **Historial de notificaciones**: registra los avisos de Yape para revisarlos después.
- **Verificación de pagos**: analiza la pantalla de pago para comprobar los datos.
- **Contactos de confianza**: guarda personas autorizadas y avisa ante movimientos extraños.
- **Modo antirrobo**: activa ubicación, captura de cámara y reporte a contactos.
- **Perfiles de usuario**: interfaz adaptada para niños, adultos y personas mayores.
- **Seguridad**: análisis de rostro y verificación en el propio dispositivo.
- **Ajustes**: tamaño de texto, permisos, cámara, notificaciones y historial.

## Requisitos

- Android 8.0 (API 26) o superior.
- Android Studio con Android SDK 34.
- JDK 17.

## Compilar

```bash
git clone https://github.com/YongllyPM/YapeGuard.git
cd YapeGuard
./gradlew assembleDebug
```

En Windows:

```powershell
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Permisos

La app solicita permisos de notificaciones, cámara, ubicación y acceso a notificaciones.
Son necesarios para las funciones de seguridad y se pueden desactivar desde los ajustes de
Android.

## Estado

Versión **1.0.0**. Es una compilación de prueba (debug) para instalar manualmente. Todavía
no está publicada en Google Play.

## Autor

[YongllyPM](https://github.com/YongllyPM)
