"""Lógica compartida de Ecualizador PC: estado, paletas, Equalizer APO y actualizaciones."""

from __future__ import annotations

import json
import os
import random
import tempfile
import time
import urllib.request
from dataclasses import dataclass, field
from pathlib import Path
from typing import Optional

APP_NAME = "EcualizadorPC"
APP_DISPLAY_NAME = "Ecualizador PC"
APP_VERSION = "1.3.1"

GITHUB_REPO = "angelrosariobv-cpu/ecualizador-android"
RELEASES_LATEST_URL = f"https://api.github.com/repos/{GITHUB_REPO}/releases/latest"
RELEASES_PAGE_URL = f"https://github.com/{GITHUB_REPO}/releases"

FREQUENCIES_HZ = [60, 170, 310, 600, 1000, 3000, 6000, 12000, 14000, 16000]
BAND_LABELS = ["60", "170", "310", "600", "1k", "3k", "6k", "12k", "14k", "16k"]
BAND_DESCRIPTIONS = [
    "Graves profundos: bombo y subgraves. Sube para más potencia; baja para un sonido más limpio.",
    "Graves: cuerpo de bajos y bases. Sube para calidez; baja si el sonido se ve turbio.",
    "Medios graves: calidez de voces masculinas y cajas. Con exceso suena a caja de cartón.",
    "Medios bajos: cuerpo de instrumentos. Con exceso el sonido se vuelve nasal o apagado.",
    "Medios: presencia de voces y guitarras. Sube para claridad; baja para suavizar.",
    "Presencia: definición de voces y detalle. Con exceso puede cansar el oído.",
    "Medios agudos: brillo de consonantes y ataque de platillos.",
    "Agudos: aire, brillo y detalle de cuerdas y platillos.",
    "Agudos altos: chispa y aire sutil. Con exceso puede sonar sibilante.",
    "Ultra agudos: brillo y aire del ambiente. Muchos oídos apenas lo perciben.",
]
BAND_COUNT = len(FREQUENCIES_HZ)
MIN_DB = -12
MAX_DB = 12
MAX_BOOST_DB = 12

EQ_INCLUDE_FILE = "riff_eq.txt"
DEFAULT_APO_DIR = Path(r"C:\Program Files\EqualizerAPO\config")
FALLBACK_APO_DIR = Path(r"C:\Program Files (x86)\EqualizerAPO\config")

# Mismo orden y colores que las paletas de la app Android.
PALETTES: list[dict[str, str]] = [
    {"id": "neon", "name": "Neón", "primary": "#FF2E97", "secondary": "#22D3EE", "accent": "#2A0A22"},
    {"id": "acido", "name": "Verde ácido", "primary": "#A3E635", "secondary": "#FDE047", "accent": "#15240A"},
    {"id": "electrico", "name": "Azul eléctrico", "primary": "#3B82F6", "secondary": "#818CF8", "accent": "#0B1533"},
    {"id": "fuego", "name": "Naranja fuego", "primary": "#FB923C", "secondary": "#FBBF24", "accent": "#2B1408"},
    {"id": "ultravioleta", "name": "Ultravioleta", "primary": "#A855F7", "secondary": "#F472B6", "accent": "#1E0A2E"},
    {"id": "turquesa", "name": "Turquesa", "primary": "#2DD4BF", "secondary": "#6EE7B7", "accent": "#062A28"},
    {"id": "laser", "name": "Rojo láser", "primary": "#EF4444", "secondary": "#FB7185", "accent": "#2B0A0E"},
    {"id": "dorado", "name": "Dorado", "primary": "#FBBF24", "secondary": "#F97316", "accent": "#2A1B06"},
]


def palette_at(index: int) -> dict[str, str]:
    try:
        idx = int(index)
    except (TypeError, ValueError):
        idx = 0
    if not 0 <= idx < len(PALETTES):
        idx = 0
    return PALETTES[idx]


def random_palette_index(current: int) -> int:
    choices = [i for i in range(len(PALETTES)) if i != current]
    return random.choice(choices)


# --- Colores -------------------------------------------------------------

def hex_to_rgb(value: str) -> tuple[int, int, int]:
    value = value.lstrip("#")
    return int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16)


def rgb_to_hex(rgb: tuple[float, float, float]) -> str:
    r, g, b = (max(0, min(255, int(round(c)))) for c in rgb)
    return f"#{r:02X}{g:02X}{b:02X}"


def mix_hex(color_a: str, color_b: str, amount: float) -> str:
    a = hex_to_rgb(color_a)
    b = hex_to_rgb(color_b)
    return rgb_to_hex(tuple(x + (y - x) * amount for x, y in zip(a, b)))


# --- Estado persistente --------------------------------------------------

def _as_bool(value: object, default: bool = False) -> bool:
    if isinstance(value, bool):
        return value
    if isinstance(value, str):
        return value.strip().lower() in ("1", "true", "yes", "on")
    if isinstance(value, (int, float)):
        return bool(value)
    return default


@dataclass
class EqState:
    enabled: bool = False
    bands: list[int] = field(default_factory=lambda: [0] * BAND_COUNT)
    boost_db: int = 0
    locked: bool = False
    palette_index: int = 0
    apo_dir: str = ""
    minimize_to_tray: bool = True
    autostart: bool = False

    def normalized(self) -> "EqState":
        raw_bands = self.bands if isinstance(self.bands, list) else []
        bands: list[int] = []
        for i in range(BAND_COUNT):
            try:
                value = int(raw_bands[i]) if i < len(raw_bands) else 0
            except (TypeError, ValueError):
                value = 0
            bands.append(max(MIN_DB, min(MAX_DB, value)))
        try:
            boost = int(self.boost_db)
        except (TypeError, ValueError):
            boost = 0
        try:
            palette = int(self.palette_index)
        except (TypeError, ValueError):
            palette = 0
        if not 0 <= palette < len(PALETTES):
            palette = 0
        return EqState(
            enabled=_as_bool(self.enabled),
            bands=bands,
            boost_db=max(0, min(MAX_BOOST_DB, boost)),
            locked=_as_bool(self.locked),
            palette_index=palette,
            apo_dir=str(self.apo_dir or "").strip(),
            minimize_to_tray=_as_bool(self.minimize_to_tray, True),
            autostart=_as_bool(self.autostart),
        )


def app_data_dir() -> Path:
    base = os.environ.get("APPDATA") or str(Path.home())
    return Path(base) / APP_NAME


def state_file() -> Path:
    return app_data_dir() / "config.json"


def load_state(path: Optional[Path] = None) -> EqState:
    target = path or state_file()
    try:
        data = json.loads(target.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return EqState().normalized()
    if not isinstance(data, dict):
        return EqState().normalized()
    fields = EqState.__dataclass_fields__
    kwargs = {key: data[key] for key in fields if key in data}
    try:
        return EqState(**kwargs).normalized()
    except TypeError:
        return EqState().normalized()


def atomic_write_text(path: Path, text: str) -> None:
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(prefix=path.name + ".", suffix=".tmp", dir=str(path.parent))
    tmp = Path(tmp_name)
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as handle:
            handle.write(text)
        os.replace(tmp, path)
    except Exception:
        try:
            tmp.unlink(missing_ok=True)
        except OSError:
            pass
        raise


def save_state(state: EqState, path: Optional[Path] = None) -> None:
    target = path or state_file()
    data = state.normalized()
    payload = {
        "enabled": data.enabled,
        "bands": data.bands,
        "boost_db": data.boost_db,
        "locked": data.locked,
        "palette_index": data.palette_index,
        "apo_dir": data.apo_dir,
        "minimize_to_tray": data.minimize_to_tray,
        "autostart": data.autostart,
    }
    atomic_write_text(target, json.dumps(payload, ensure_ascii=False, indent=2) + "\n")


# --- Equalizer APO -------------------------------------------------------

def resolve_apo_dir(state: EqState) -> Path:
    custom = state.apo_dir.strip()
    if custom:
        return Path(custom)
    for candidate in (DEFAULT_APO_DIR, FALLBACK_APO_DIR):
        if candidate.is_dir():
            return candidate
    return DEFAULT_APO_DIR


def build_eq_config(state: EqState) -> str:
    st = state.normalized()
    header = f"# {APP_DISPLAY_NAME} v{APP_VERSION} - archivo generado automáticamente"
    if not st.enabled:
        return (
            header
            + "\n# Ecualizador APAGADO (bypass): no se aplica ninguna ganancia.\n"
        )
    eq_line = "GraphicEQ: " + "; ".join(
        f"{freq} {gain}" for freq, gain in zip(FREQUENCIES_HZ, st.bands)
    )
    lines = [
        header,
        f"# No edites este archivo a mano: se sobrescribe desde {APP_DISPLAY_NAME}.",
        f"Preamp: {st.boost_db} dB",
        eq_line,
    ]
    return "\n".join(lines) + "\n"


def write_eq_config(state: EqState, config_dir: Path) -> Path:
    config_dir = Path(config_dir)
    if not config_dir.is_dir():
        raise FileNotFoundError(f"La carpeta no existe: {config_dir}")
    target = config_dir / EQ_INCLUDE_FILE
    text = build_eq_config(state)
    last_error: Optional[Exception] = None
    for attempt in range(3):
        try:
            atomic_write_text(target, text)
            return target
        except PermissionError as exc:
            last_error = exc
            if attempt < 2:
                time.sleep(0.08)
    assert last_error is not None
    raise last_error


def include_is_present(config_dir: Path) -> bool:
    config_file = Path(config_dir) / "config.txt"
    try:
        text = config_file.read_text(encoding="utf-8", errors="ignore")
    except OSError:
        return False
    for line in text.splitlines():
        normalized = line.strip().lower().replace("\\", "/")
        if normalized.startswith("include:") and EQ_INCLUDE_FILE in normalized:
            return True
    return False


# --- Actualizaciones -----------------------------------------------------

@dataclass
class UpdateInfo:
    available: bool
    has_exe: bool
    version: str
    download_url: Optional[str]
    message: str


def parse_version(tag: str) -> tuple[int, int, int, int]:
    cleaned = str(tag or "").strip().lstrip("vV")
    numbers: list[int] = []
    for part in cleaned.split("."):
        digits = "".join(ch for ch in part if ch.isdigit())
        numbers.append(int(digits) if digits else 0)
        if len(numbers) == 4:
            break
    while len(numbers) < 4:
        numbers.append(0)
    return numbers[0], numbers[1], numbers[2], numbers[3]


def check_for_update() -> UpdateInfo:
    request = urllib.request.Request(
        RELEASES_LATEST_URL,
        headers={
            "Accept": "application/vnd.github+json",
            "User-Agent": f"{APP_NAME}/{APP_VERSION}",
        },
    )
    with urllib.request.urlopen(request, timeout=12) as response:
        data = json.loads(response.read().decode("utf-8"))

    tag = str(data.get("tag_name") or "").strip()
    assets = data.get("assets") or []
    exe_asset = None
    for asset in assets:
        name = str(asset.get("name") or "")
        if name.lower().endswith(".exe"):
            exe_asset = asset
            break

    if exe_asset is None:
        return UpdateInfo(
            available=False,
            has_exe=False,
            version=tag,
            download_url=None,
            message=(
                f"La última versión publicada ({tag or 'desconocida'}) todavía no incluye "
                "un .exe para PC."
            ),
        )

    download_url = str(exe_asset.get("browser_download_url") or RELEASES_PAGE_URL)
    if parse_version(tag) > parse_version(APP_VERSION):
        return UpdateInfo(
            available=True,
            has_exe=True,
            version=tag,
            download_url=download_url,
            message=f"Nueva versión para PC disponible: {tag}",
        )
    return UpdateInfo(
        available=False,
        has_exe=True,
        version=tag,
        download_url=download_url,
        message=f"Ya tienes la última versión para PC ({APP_VERSION}).",
    )
