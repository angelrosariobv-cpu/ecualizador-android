# Ecualizador (Android)

Ecualizador global para Android, **sin anuncios, sin rastreadores y sin nada de más**. Solo lo esencial: ajusta el sonido de todo el sistema desde una sola pantalla.

## Qué hace

- **10 bandas** (60 Hz – 16 kHz) con descripciones claras de cada una en español.
- **Refuerzo de volumen** (boost) de 0 a +12 dB.
- **Bypass** con un switch: apágalo y vuelve al sonido original al instante.
- **Servicio en segundo plano** con notificación permanente, para que el efecto no muera al cambiar de app.
- Los ajustes **se guardan** y se reaplican al reiniciar la app o el dispositivo.
- No requiere root. Usa el `Equalizer` de Android (`android.media.audiofx`).

## Instalar

1. Descarga el APK más reciente desde la sección [**Releases**](https://github.com/angelrosariobv-cpu/ecualizador-android/releases).
2. Ábrelo y acepta instalar apps de origen desconocido (Android lo pedirá una vez).
3. Instalada la app, desactiva la optimización de batería cuando te lo sugiera, para que el ecualizador no se apague en segundo plano.

## Compilar

El APK se genera automáticamente con GitHub Actions en cada push a `main`:

- **Actions:** https://github.com/angelrosariobv-cpu/ecualizador-android/actions
- Artefacto: `ecualizador-debug-apk` (APK debug firmado para pruebas).

Manualmente:

```
./gradlew assembleDebug
```

Requisitos: JDK 17, Android SDK 34.

## Licencia

MIT. Haz lo que quieras con el código.
