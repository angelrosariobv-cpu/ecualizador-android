"""Genera pc-app/assets/icon.ico con el diseño del ecualizador (paleta neón)."""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw

import core


def build_icon(size: int = 512) -> Image.Image:
    palette = core.palette_at(0)
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)

    accent = core.hex_to_rgb(palette["accent"])
    primary = core.hex_to_rgb(palette["primary"])
    secondary = core.hex_to_rgb(palette["secondary"])
    glow = core.hex_to_rgb(core.mix_hex(palette["accent"], palette["secondary"], 0.22))
    background = core.hex_to_rgb(core.mix_hex(palette["accent"], "#05070B", 0.35))

    draw.rounded_rectangle(
        (int(size * 0.04), int(size * 0.04), int(size * 0.96), int(size * 0.96)),
        radius=int(size * 0.22),
        fill=background + (255,),
    )
    draw.ellipse(
        (int(size * 0.60), int(size * 0.02), int(size * 1.02), int(size * 0.44)),
        fill=glow + (255,),
    )

    bars = [
        (0.28, 0.44, 0.62),
        (0.39, 0.33, 0.72),
        (0.50, 0.22, 0.82),
        (0.61, 0.35, 0.70),
        (0.72, 0.46, 0.60),
    ]
    width = int(size * 0.065)
    for index, (x, top, bottom) in enumerate(bars):
        color = secondary if index == 2 else primary
        cx = int(size * x)
        draw.rounded_rectangle(
            (cx - width // 2, int(size * top), cx + width // 2, int(size * bottom)),
            radius=width // 2,
            fill=color + (255,),
        )
    return image


def main() -> None:
    target = Path(__file__).resolve().parent / "assets" / "icon.ico"
    target.parent.mkdir(parents=True, exist_ok=True)
    image = build_icon(512)
    sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
    image.save(target, format="ICO", sizes=sizes)
    print(f"Icono generado: {target}")


if __name__ == "__main__":
    main()
