# Ecualizador PC (Windows 11)

Interfaz gráfica de escritorio para **Equalizer APO** con el mismo ecualizador de 10 bandas
que la app Android: 60, 170, 310, 600, 1000, 3000, 6000, 12000, 14000 y 16000 Hz
(de -12 dB a +12 dB), refuerzo de volumen (Preamp) y ON/OFF con bypass.

## Requisitos

1. [Equalizer APO](https://sourceforge.net/projects/equalizerapo/) instalado (normalmente en
   `C:\Program Files\EqualizerAPO\config\`).
2. Añadir **una sola vez** esta línea en `config.txt` de Equalizer APO:

   ```text
   Include: riff_eq.txt
   ```

   La app detecta la carpeta de configuración, permite cambiarla si es distinta, y actualiza
   `riff_eq.txt` en tiempo real. También tiene un botón **Copiar Include** y **Abrir config.txt**.

## Uso

- **ON/OFF**: activa el ecualizador o deja el archivo en modo bypass (conserva los valores).
- **Reset**: devuelve las 10 bandas y el refuerzo de volumen a 0 dB.
- **Candado**: bloquea sliders de bandas y refuerzo para evitar cambios accidentales.
- **Paleta**: al abrir la app se elige una paleta vibrante distinta a la anterior; el botón
  pequeño de paleta del encabezado cambia de color al instante.
- **Bandeja del sistema**: opción para minimizar a la bandeja al cerrar y menú con
  Abrir / Cambiar paleta / Salir.
- **Auto-inicio con Windows**: opción en la tarjeta "Sistema" (registro `HKCU\...\Run`).
- **Buscar actualización**: consulta el último Release de GitHub y avisa si hay un `.exe` más nuevo.

Los ajustes se guardan en `%APPDATA%\EcualizadorPC\config.json`.

## Ejecutar desde código fuente

```powershell
cd pc-app
pip install -r requirements.txt
python main.py
```

## Compilar el .exe

El workflow `.github/workflows/build-exe.yml` compila `EcualizadorPC.exe` en `windows-latest`
con PyInstaller (`--onefile --noconsole`) al hacer push a `main`/tag o manualmente
(`workflow_dispatch`). El artefacto se llama `ecualizador-pc-exe` y, en tags `v*`, también se
sube al GitHub Release.

Para compilar en local:

```powershell
cd pc-app
pip install -r requirements.txt
python make_icon.py
pyinstaller --noconfirm --onefile --noconsole --name EcualizadorPC `
  --icon assets/icon.ico --collect-all customtkinter --collect-submodules pystray main.py
```
