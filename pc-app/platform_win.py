"""Utilidades específicas de Windows: auto-inicio y bandeja del sistema."""

from __future__ import annotations

import os
import sys
from pathlib import Path
from typing import Callable

from core import APP_NAME, hex_to_rgb, mix_hex

AUTOSTART_KEY = r"Software\Microsoft\Windows\CurrentVersion\Run"
AUTOSTART_VALUE = "EcualizadorPC"


def autostart_command() -> str:
    if getattr(sys, "frozen", False):
        return f'"{sys.executable}" --minimized'
    exe = Path(sys.executable)
    pythonw = exe.with_name("pythonw.exe")
    interpreter = pythonw if pythonw.exists() else exe
    script = Path(__file__).resolve().parent / "main.py"
    return f'"{interpreter}" "{script}" --minimized'


def set_autostart(enabled: bool) -> None:
    if os.name != "nt":
        return
    import winreg

    with winreg.CreateKeyEx(
        winreg.HKEY_CURRENT_USER, AUTOSTART_KEY, 0, winreg.KEY_SET_VALUE
    ) as key:
        if enabled:
            winreg.SetValueEx(key, AUTOSTART_VALUE, 0, winreg.REG_SZ, autostart_command())
        else:
            try:
                winreg.DeleteValue(key, AUTOSTART_VALUE)
            except FileNotFoundError:
                pass


def is_autostart_enabled() -> bool:
    if os.name != "nt":
        return False
    import winreg

    try:
        with winreg.OpenKey(
            winreg.HKEY_CURRENT_USER, AUTOSTART_KEY, 0, winreg.KEY_READ
        ) as key:
            value, _ = winreg.QueryValueEx(key, AUTOSTART_VALUE)
            return bool(str(value).strip())
    except OSError:
        return False


def make_tray_image(palette: dict[str, str], size: int = 64):
    """Dibuja el icono de la bandeja con las barras del ecualizador y la paleta activa."""
    from PIL import Image, ImageDraw

    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)

    accent = hex_to_rgb(palette["accent"])
    primary = hex_to_rgb(palette["primary"])
    secondary = hex_to_rgb(palette["secondary"])
    glow = hex_to_rgb(mix_hex(palette["accent"], palette["secondary"], 0.22))

    draw.rounded_rectangle(
        (2, 2, size - 3, size - 3),
        radius=max(6, size // 5),
        fill=accent + (255,),
    )
    draw.ellipse(
        (int(size * 0.62), int(size * 0.02), int(size * 1.06), int(size * 0.46)),
        fill=glow + (255,),
    )

    bars = [
        (0.30, 0.44, 0.60),
        (0.40, 0.34, 0.70),
        (0.50, 0.24, 0.80),
        (0.60, 0.36, 0.68),
        (0.70, 0.46, 0.58),
    ]
    width = max(3, int(size * 0.06))
    for index, (x, top, bottom) in enumerate(bars):
        color = secondary if index == 2 else primary
        cx = int(size * x)
        draw.rounded_rectangle(
            (cx - width // 2, int(size * top), cx + width // 2, int(size * bottom)),
            radius=width // 2,
            fill=color + (255,),
        )
    return image


class TrayController:
    """Envuelve pystray para mostrar/ocultar la ventana desde la bandeja."""

    def __init__(
        self,
        palette: dict[str, str],
        on_show: Callable[[], None],
        on_palette: Callable[[], None],
        on_quit: Callable[[], None],
    ) -> None:
        self._palette = palette
        self._on_show = on_show
        self._on_palette = on_palette
        self._on_quit = on_quit
        self._icon = None

    def start(self) -> None:
        import pystray

        menu = pystray.Menu(
            pystray.MenuItem(
                "Abrir Ecualizador PC",
                lambda icon, item: self._on_show(),
                default=True,
            ),
            pystray.MenuItem("Cambiar paleta", lambda icon, item: self._on_palette()),
            pystray.Menu.SEPARATOR,
            pystray.MenuItem("Salir", lambda icon, item: self._on_quit()),
        )
        self._icon = pystray.Icon(
            APP_NAME, make_tray_image(self._palette), "Ecualizador PC", menu
        )
        self._icon.run_detached()

    def update_palette(self, palette: dict[str, str]) -> None:
        self._palette = palette
        icon = self._icon
        if icon is not None:
            try:
                icon.icon = make_tray_image(palette)
            except Exception:
                pass

    def stop(self) -> None:
        icon = self._icon
        self._icon = None
        if icon is not None:
            try:
                icon.stop()
            except Exception:
                pass
