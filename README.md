# Ecualizador (Android)

Ecualizador global para Android, **sin anuncios, sin rastreadores y sin nada de más**. Solo lo esencial: ajusta el sonido de todo el sistema desde una sola pantalla.

## Qué hace

- **10 bandas** (60 Hz – 16 kHz) con descripciones claras de cada una en español.
- **Refuerzo de volumen** (boost) de 0 a +12 dB.
- **Bypass** con un switch: apágalo y vuelve al sonido original al instante.
- **Servicio en segundo plano** con notificación permanente, para que el efecto no muera al cambiar de app.
- **Se reaplica solo**: detecta cambios de reproducción y recrea los efectos si Android los suelta, sin apagar y encender a mano.
- **Actualizaciones desde GitHub Releases**: botón "Buscar actualización" que descarga e instala el nuevo APK.
- Los ajustes **se guardan** y se reaplican al reiniciar la app o el dispositivo.
- No requiere root. Usa `DynamicsProcessing` en Android 9+ y `Equalizer` como alternativa.

## Instalar

1. Descarga el APK más reciente desde la sección [**Releases**](https://github.com/angelrosariobv-cpu/ecualizador-android/releases).
2. Ábrelo y acepta instalar apps de origen desconocido (Android lo pedirá una vez).
3. Instalada la app, desactiva la optimización de batería cuando te lo sugiera, para que el ecualizador no se apague en segundo plano.

## Compilar

El APK se genera automáticamente con GitHub Actions en cada push a `main`:

- **Actions:** https://github.com/angelrosariobv-cpu/ecualizador-android/actions
- Artefacto: `ecualizador-debug-apk`.
- **Release:** se publica automáticamente al subir un tag `v*` (el tag debe coincidir con `versionName`, p. ej. `v1.1`), o manualmente desde Actions marcando `publish_release`.

El APK se firma con un keystore fijo guardado en los secretos del repositorio (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`), de modo que las actualizaciones posteriores son compatibles entre sí. El APK de la versión 1.0 (firmado con clave debug temporal) hay que desinstalarlo una sola vez antes de instalar la 1.1.

Manualmente:

```
./gradlew assembleDebug
```

Requisitos: JDK 17, Android SDK 34.

## Licencia

MIT. Haz lo que quieras con el código.
