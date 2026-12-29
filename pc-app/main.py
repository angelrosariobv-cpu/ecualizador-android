"""Ecualizador PC: interfaz CustomTkinter para Equalizer APO en Windows 11."""

from __future__ import annotations

import argparse
import os
import queue
import threading
import tkinter as tk
import webbrowser
from pathlib import Path
from tkinter import filedialog, messagebox
from typing import Callable, Optional

import customtkinter as ctk
from PIL import Image, ImageDraw, ImageTk

import core
from platform_win import (
    TrayController,
    is_autostart_enabled,
    make_tray_image,
    set_autostart,
)

BG = "#090B0F"
ON_BG = "#E8ECF4"
MUTED = "#9AA4B6"
AMBER = "#FBBF24"
ERROR = "#FB7185"
KNOB = "#F8FAFC"
ON_PRIMARY = "#0B0B12"


def app_font(size: int, weight: str = "normal") -> ctk.CTkFont:
    return ctk.CTkFont(family="Segoe UI", size=size, weight=weight)


def format_db(value: int) -> str:
    return f"+{value} dB" if value > 0 else f"{value} dB"


def make_palette_icon(palette: dict[str, str]) -> ctk.CTkImage:
    size = 40
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    primary = core.hex_to_rgb(palette["primary"])
    secondary = core.hex_to_rgb(palette["secondary"])
    accent = core.hex_to_rgb(palette["accent"])
    draw.rounded_rectangle(
        (3, 3, size - 4, size - 4),
        radius=size // 3,
        fill=accent + (255,),
        outline=primary + (255,),
        width=2,
    )
    draw.ellipse((size * 0.22, size * 0.24, size * 0.42, size * 0.44), fill=primary + (255,))
    draw.ellipse((size * 0.52, size * 0.22, size * 0.72, size * 0.42), fill=secondary + (255,))
    draw.ellipse((size * 0.36, size * 0.54, size * 0.58, size * 0.76), fill=(248, 250, 252, 255))
    return ctk.CTkImage(light_image=image, dark_image=image, size=(20, 20))


def make_lock_icon(color_hex: str, locked: bool) -> ctk.CTkImage:
    size = 40
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    color = core.hex_to_rgb(color_hex) + (255,)
    width = 3
    draw.rounded_rectangle(
        (size * 0.24, size * 0.45, size * 0.76, size * 0.84),
        radius=size * 0.09,
        outline=color,
        width=width,
    )
    draw.ellipse((size * 0.45, size * 0.58, size * 0.55, size * 0.68), fill=color)
    if locked:
        draw.arc(
            (size * 0.32, size * 0.16, size * 0.68, size * 0.58),
            start=180,
            end=360,
            fill=color,
            width=width,
        )
        draw.line((size * 0.32, size * 0.37, size * 0.32, size * 0.47), fill=color, width=width)
        draw.line((size * 0.68, size * 0.37, size * 0.68, size * 0.47), fill=color, width=width)
    else:
        draw.arc(
            (size * 0.34, size * 0.14, size * 0.70, size * 0.54),
            start=190,
            end=335,
            fill=color,
            width=width,
        )
        draw.line((size * 0.35, size * 0.36, size * 0.35, size * 0.47), fill=color, width=width)
    return ctk.CTkImage(light_image=image, dark_image=image, size=(20, 20))


class EqualizerPCApp(ctk.CTk):

    def __init__(self, start_minimized: bool = False) -> None:
        super().__init__()

        self._start_minimized = start_minimized
        self.eq_state = core.load_state()
        self.eq_state.palette_index = core.random_palette_index(self.eq_state.palette_index)
        self.eq_state = self.eq_state.normalized()
        self.palette = core.palette_at(self.eq_state.palette_index)

        try:
            self.eq_state.autostart = is_autostart_enabled()
        except Exception:
            pass

        self._loading = True
        self._write_job: Optional[str] = None
        self._closing = False
        self._checking_update = False
        self._download_url: Optional[str] = None
        self._tray: Optional[TrayController] = None
        self._ui_queue: "queue.Queue[Callable[[], None]]" = queue.Queue()
        self._visible_desc: set[int] = set()
        self._window_icon = None

        self.title("Ecualizador PC")
        self.geometry("600x900")
        self.minsize(540, 640)
        self.configure(fg_color=BG)
        self.protocol("WM_DELETE_WINDOW", self.on_close)

        self._cards: list[ctk.CTkFrame] = []
        self._title_labels: list[ctk.CTkLabel] = []
        self._muted_labels: list[ctk.CTkLabel] = []
        self._dividers: list[ctk.CTkFrame] = []
        self._outline_buttons: list[ctk.CTkButton] = []
        self._primary_buttons: list[ctk.CTkButton] = []
        self._icon_buttons: list[ctk.CTkButton] = []
        self._help_buttons: list[ctk.CTkButton] = []
        self._switches: list[ctk.CTkSwitch] = []
        self._band_sliders: list[ctk.CTkSlider] = []
        self._band_value_labels: list[ctk.CTkLabel] = []
        self._band_desc_labels: list[ctk.CTkLabel] = []

        self._build_ui()
        self.apply_palette()
        self._refresh_values()
        self._refresh_apo_status()
        self._loading = False

        self.after(80, self._post_init)
        self.after(80, self._poll_queue)

    # --- Construcción de interfaz ---------------------------------------

    def _card(self, parent: ctk.CTkFrame) -> ctk.CTkFrame:
        card = ctk.CTkFrame(parent, fg_color="#121419", corner_radius=18, border_width=1, border_color="#2B3040")
        card.pack(fill="x", pady=(0, 14))
        self._cards.append(card)
        return card

    def _title(self, parent, text: str, size: int = 16) -> ctk.CTkLabel:
        label = ctk.CTkLabel(parent, text=text, font=app_font(size, "bold"), anchor="w")
        self._title_labels.append(label)
        return label

    def _muted(self, parent, text: str, wrap: int = 0, justify: str = "left") -> ctk.CTkLabel:
        label = ctk.CTkLabel(
            parent,
            text=text,
            font=app_font(12),
            anchor="w",
            justify=justify,
            wraplength=wrap,
        )
        self._muted_labels.append(label)
        return label

    def _divider(self, parent) -> ctk.CTkFrame:
        divider = ctk.CTkFrame(parent, height=1, corner_radius=0, fg_color="#2B3040")
        self._dividers.append(divider)
        return divider

    def _outline_button(self, parent, text: str, command, **kwargs) -> ctk.CTkButton:
        options = dict(
            text=text,
            command=command,
            height=34,
            corner_radius=10,
            border_width=1,
            fg_color="transparent",
            font=app_font(12),
        )
        options.update(kwargs)
        button = ctk.CTkButton(parent, **options)
        self._outline_buttons.append(button)
        return button

    def _primary_button(self, parent, text: str, command, **kwargs) -> ctk.CTkButton:
        options = dict(
            text=text,
            command=command,
            height=38,
            corner_radius=10,
            border_width=0,
            font=app_font(13, "bold"),
        )
        options.update(kwargs)
        button = ctk.CTkButton(parent, **options)
        self._primary_buttons.append(button)
        return button

    def _switch(self, parent, variable: tk.BooleanVar, command) -> ctk.CTkSwitch:
        switch = ctk.CTkSwitch(
            parent,
            text="",
            variable=variable,
            onvalue=True,
            offvalue=False,
            command=command,
            width=48,
            switch_width=44,
            switch_height=24,
        )
        self._switches.append(switch)
        return switch

    def _build_ui(self) -> None:
        self.scroll = ctk.CTkScrollableFrame(self, fg_color=BG, corner_radius=0)
        self.scroll.pack(fill="both", expand=True)
        self.content = ctk.CTkFrame(self.scroll, fg_color="transparent")
        self.content.pack(fill="both", expand=True, padx=18, pady=(18, 28))

        self._build_header()
        self._build_boost()
        self._build_bands()
        self._build_apo()
        self._build_updates()
        self._build_system()

    def _build_header(self) -> None:
        card = self._card(self.content)
        top = ctk.CTkFrame(card, fg_color="transparent")
        top.pack(fill="x")

        left = ctk.CTkFrame(top, fg_color="transparent")
        left.pack(side="left", fill="x", expand=True)
        self.main_title = ctk.CTkLabel(left, text="Ecualizador PC", font=app_font(24, "bold"), anchor="w")
        self.main_title.pack(anchor="w")

        status_row = ctk.CTkFrame(left, fg_color="transparent")
        status_row.pack(anchor="w", pady=(3, 0))
        self.status_dot = ctk.CTkLabel(status_row, text="●", font=app_font(13), width=14)
        self.status_dot.pack(side="left")
        self.status_label = ctk.CTkLabel(status_row, text="", font=app_font(12), anchor="w")
        self.status_label.pack(side="left", padx=(2, 0))

        self.palette_btn = ctk.CTkButton(
            top,
            text="",
            width=36,
            height=36,
            corner_radius=18,
            border_width=1,
            command=self.randomize_palette,
        )
        self.palette_btn.pack(side="left", padx=(0, 8))
        self._icon_buttons.append(self.palette_btn)

        self.enabled_var = tk.BooleanVar(value=self.eq_state.enabled)
        self.enabled_switch = self._switch(top, self.enabled_var, self._on_enabled_toggle)
        self.enabled_switch.pack(side="left")

        self.header_divider = self._divider(card)
        self.header_divider.pack(fill="x", pady=(12, 10))

        bottom = ctk.CTkFrame(card, fg_color="transparent")
        bottom.pack(fill="x")
        self.lock_btn = ctk.CTkButton(
            bottom,
            text="",
            width=36,
            height=36,
            corner_radius=18,
            border_width=1,
            command=self.toggle_lock,
        )
        self.lock_btn.pack(side="left")
        self._icon_buttons.append(self.lock_btn)

        self.lock_label = ctk.CTkLabel(bottom, text="", font=app_font(12), anchor="w")
        self.lock_label.pack(side="left", padx=(8, 0))
        self.reset_btn = self._outline_button(bottom, "Reset", self.reset, width=88)
        self.reset_btn.pack(side="right")

    def _build_boost(self) -> None:
        card = self._card(self.content)
        head = ctk.CTkFrame(card, fg_color="transparent")
        head.pack(fill="x")
        self._title(head, "Refuerzo de volumen").pack(side="left")
        self.boost_value_label = ctk.CTkLabel(head, text="", font=app_font(15, "bold"))
        self.boost_value_label.pack(side="right")

        self.boost_slider = ctk.CTkSlider(
            card,
            from_=0,
            to=core.MAX_BOOST_DB,
            number_of_steps=core.MAX_BOOST_DB,
            height=18,
            command=self._on_boost_change,
        )
        self.boost_slider.pack(fill="x", pady=(10, 4))
        self.boost_slider.set(self.eq_state.boost_db)
        self._muted(
            card,
            "Aumenta la ganancia global (Preamp en Equalizer APO). Valores altos pueden causar distorsión.",
            wrap=490,
        ).pack(fill="x")

    def _build_bands(self) -> None:
        card = self._card(self.content)
        head = ctk.CTkFrame(card, fg_color="transparent")
        head.pack(fill="x", pady=(0, 4))
        self._title(head, "Bandas").pack(side="left")
        self._muted(head, "10 bandas").pack(side="right")

        self.bands_inner = ctk.CTkFrame(card, fg_color="transparent")
        self.bands_inner.pack(fill="x")

        for index in range(core.BAND_COUNT):
            row_wrap = ctk.CTkFrame(self.bands_inner, fg_color="transparent")
            row_wrap.pack(fill="x", pady=1)
            row = ctk.CTkFrame(row_wrap, fg_color="transparent")
            row.pack(fill="x")

            freq = ctk.CTkLabel(
                row,
                text=core.BAND_LABELS[index],
                font=app_font(13, "bold"),
                width=46,
                anchor="w",
            )
            freq.pack(side="left")

            slider = ctk.CTkSlider(
                row,
                from_=core.MIN_DB,
                to=core.MAX_DB,
                number_of_steps=core.MAX_DB - core.MIN_DB,
                height=18,
                command=lambda value, i=index: self._on_band_change(i, value),
            )
            slider.pack(side="left", fill="x", expand=True, padx=(4, 4))
            slider.set(self.eq_state.bands[index])
            self._band_sliders.append(slider)

            value_label = ctk.CTkLabel(row, text="", font=app_font(12), width=64, anchor="e")
            value_label.pack(side="left", padx=(4, 0))
            self._band_value_labels.append(value_label)

            help_btn = ctk.CTkButton(
                row,
                text="?",
                width=28,
                height=28,
                corner_radius=8,
                border_width=0,
                fg_color="transparent",
                font=app_font(12, "bold"),
                command=lambda i=index: self._toggle_desc(i),
            )
            help_btn.pack(side="left", padx=(4, 0))
            self._help_buttons.append(help_btn)

            desc = ctk.CTkLabel(
                row_wrap,
                text=core.BAND_DESCRIPTIONS[index],
                font=app_font(11),
                anchor="w",
                justify="left",
                wraplength=470,
            )
            self._muted_labels.append(desc)
            self._band_desc_labels.append(desc)

    def _build_apo(self) -> None:
        card = self._card(self.content)
        self._title(card, "Equalizer APO").pack(anchor="w")
        self.apo_status_label = ctk.CTkLabel(
            card, text="", font=app_font(12), anchor="w", justify="left", wraplength=490
        )
        self.apo_status_label.pack(fill="x", pady=(6, 0))

        self._muted(card, "Carpeta de configuración de Equalizer APO").pack(anchor="w", pady=(10, 0))

        path_row = ctk.CTkFrame(card, fg_color="transparent")
        path_row.pack(fill="x", pady=(4, 0))
        self.apo_var = tk.StringVar(value=str(core.resolve_apo_dir(self.eq_state)))
        self.apo_entry = ctk.CTkEntry(
            path_row, textvariable=self.apo_var, height=34, font=app_font(12)
        )
        self.apo_entry.pack(side="left", fill="x", expand=True)
        self.apo_entry.bind("<Return>", lambda _event: self.apply_apo_path())
        self.browse_btn = self._outline_button(path_row, "Examinar…", self.browse_apo_dir, width=92)
        self.browse_btn.pack(side="left", padx=(6, 0))

        actions = ctk.CTkFrame(card, fg_color="transparent")
        actions.pack(fill="x", pady=(8, 0))
        self.apply_path_btn = self._outline_button(actions, "Aplicar ruta", self.apply_apo_path)
        self.open_apo_btn = self._outline_button(actions, "Abrir carpeta", self.open_apo_folder)
        self.copy_include_btn = self._outline_button(actions, "Copiar Include", self.copy_include)
        self.open_config_btn = self._outline_button(actions, "Abrir config.txt", self.open_config_txt)
        for column, button in enumerate(
            (self.apply_path_btn, self.open_apo_btn, self.copy_include_btn, self.open_config_btn)
        ):
            button.grid(row=0, column=column, sticky="ew", padx=(0 if column == 0 else 6, 0))
            actions.grid_columnconfigure(column, weight=1)

        self.include_status_label = ctk.CTkLabel(
            card, text="", font=app_font(11), anchor="w", justify="left", wraplength=490
        )
        self.include_status_label.pack(fill="x", pady=(8, 0))
        self._muted(
            card,
            f"Añade una sola vez 'Include: {core.EQ_INCLUDE_FILE}' en config.txt. "
            "La app sobrescribe riff_eq.txt en tiempo real con tu ecualización.",
            wrap=490,
        ).pack(fill="x", pady=(4, 0))

    def _build_updates(self) -> None:
        card = self._card(self.content)
        self._title(card, "Actualizaciones").pack(anchor="w")
        self._muted(card, f"Versión instalada: v{core.APP_VERSION}").pack(anchor="w", pady=(4, 0))
        self.update_status_label = ctk.CTkLabel(
            card,
            text="Pulsa para buscar una versión más reciente para PC.",
            font=app_font(12),
            anchor="w",
            justify="left",
            wraplength=490,
        )
        self.update_status_label.pack(fill="x", pady=(8, 0))
        self.update_btn = self._primary_button(
            card, "Buscar actualización", self.check_updates, height=38
        )
        self.update_btn.pack(fill="x", pady=(10, 0))
        self.download_btn = self._primary_button(
            card, "Descargar EcualizadorPC.exe", self._open_download
        )

    def _build_system(self) -> None:
        card = self._card(self.content)
        self._title(card, "Sistema").pack(anchor="w")

        tray_row = ctk.CTkFrame(card, fg_color="transparent")
        tray_row.pack(fill="x", pady=(8, 0))
        self._title(tray_row, "Minimizar a la bandeja al cerrar", size=13).pack(side="left")
        self.tray_var = tk.BooleanVar(value=self.eq_state.minimize_to_tray)
        self._switch(tray_row, self.tray_var, self._on_tray_toggle).pack(side="right")
        self._muted(
            card,
            "Al cerrar la ventana la app seguirá activa en la bandeja del sistema. "
            "Haz clic derecho en el icono para abrirla o salir.",
            wrap=490,
        ).pack(fill="x", pady=(2, 0))

        auto_row = ctk.CTkFrame(card, fg_color="transparent")
        auto_row.pack(fill="x", pady=(10, 0))
        self._title(auto_row, "Iniciar con Windows", size=13).pack(side="left")
        self.autostart_var = tk.BooleanVar(value=self.eq_state.autostart)
        self._switch(auto_row, self.autostart_var, self._on_autostart_toggle).pack(side="right")
        self._muted(
            card,
            "Se inicia minimizado en la bandeja del sistema al encender el equipo.",
            wrap=490,
        ).pack(fill="x", pady=(2, 0))

    # --- Paleta y tema ---------------------------------------------------

    def apply_palette(self) -> None:
        p = self.palette
        primary = p["primary"]
        secondary = p["secondary"]
        accent = p["accent"]

        surface = core.mix_hex("#121419", accent, 0.4)
        surface_variant = core.mix_hex("#1A1D26", accent, 0.4)
        border = core.mix_hex("#2B3040", primary, 0.28)
        border_soft = core.mix_hex("#202430", primary, 0.2)
        track = core.mix_hex(BG, primary, 0.2)

        self.configure(fg_color=BG)
        self.scroll.configure(
            fg_color=BG,
            scrollbar_button_color=border,
            scrollbar_button_hover_color=primary,
        )
        self.content.configure(fg_color="transparent")

        for card in self._cards:
            card.configure(fg_color=surface, border_color=border)
        for label in self._title_labels:
            label.configure(text_color=ON_BG)
        for label in self._muted_labels:
            label.configure(text_color=MUTED)
        for divider in self._dividers:
            divider.configure(fg_color=border_soft)

        self.main_title.configure(text_color=ON_BG)
        self.palette_btn.configure(
            fg_color=surface_variant,
            hover_color=core.mix_hex(surface_variant, primary, 0.25),
            border_color=primary,
            image=make_palette_icon(p),
        )
        locked = self.eq_state.locked
        lock_color = primary if locked else MUTED
        self.lock_btn.configure(
            fg_color=surface_variant if locked else "transparent",
            hover_color=core.mix_hex(surface_variant, primary, 0.25),
            border_color=primary if locked else border_soft,
            image=make_lock_icon(lock_color, locked),
        )

        self.reset_btn.configure(
            border_color=border,
            text_color=ON_BG,
            hover_color=surface_variant,
        )
        for button in self._outline_buttons:
            button.configure(
                border_color=border,
                text_color=ON_BG,
                hover_color=surface_variant,
            )
        for button in self._primary_buttons:
            button.configure(
                fg_color=primary,
                hover_color=secondary,
                text_color=ON_PRIMARY,
            )
        for button in self._help_buttons:
            button.configure(
                text_color=MUTED,
                hover_color=surface_variant,
            )
        self.apo_entry.configure(
            fg_color=surface_variant,
            border_color=border_soft,
            text_color=ON_BG,
            placeholder_text_color=MUTED,
        )
        for switch in self._switches:
            switch.configure(
                fg_color=border_soft,
                progress_color=primary,
                button_color=KNOB,
                button_hover_color=secondary,
            )

        slider_enabled = not locked
        for slider in self._band_sliders + [self.boost_slider]:
            slider.configure(
                progress_color=primary if slider_enabled else MUTED,
                button_color=primary if slider_enabled else MUTED,
                button_hover_color=secondary if slider_enabled else MUTED,
                fg_color=track if slider_enabled else border_soft,
                state="normal" if slider_enabled else "disabled",
            )

        self._refresh_values()
        self._refresh_apo_status()
        if self._tray is not None:
            self._tray.update_palette(p)
        try:
            self._window_icon = ImageTk.PhotoImage(make_tray_image(p, size=64))
            self.iconphoto(True, self._window_icon)
        except Exception:
            pass

    def _refresh_values(self) -> None:
        p = self.palette
        primary = p["primary"]
        locked = self.eq_state.locked

        self.status_dot.configure(text_color=primary if self.eq_state.enabled else MUTED)
        self.status_label.configure(
            text="Activo" if self.eq_state.enabled else "Apagado (bypass)",
            text_color=primary if self.eq_state.enabled else MUTED,
        )
        self.lock_label.configure(
            text="Sliders bloqueados" if locked else "Sliders desbloqueados",
            text_color=primary if locked else MUTED,
        )
        self.boost_value_label.configure(
            text=format_db(self.eq_state.boost_db),
            text_color=primary if self.eq_state.boost_db > 0 and not locked else MUTED,
        )
        for index, label in enumerate(self._band_value_labels):
            value = self.eq_state.bands[index]
            label.configure(
                text=format_db(value),
                text_color=primary if value != 0 and not locked else MUTED,
            )

    def _refresh_apo_status(self, error: Optional[str] = None) -> None:
        path = self._current_apo_dir()
        exists = path.is_dir()
        has_config = (path / "config.txt").is_file()
        include = core.include_is_present(path) if exists else False
        primary = self.palette["primary"]

        if error:
            self.apo_status_label.configure(text=error, text_color=AMBER)
        elif exists and has_config:
            self.apo_status_label.configure(
                text=f"Equalizer APO detectado en: {path}", text_color=primary
            )
        elif exists:
            self.apo_status_label.configure(
                text=f"La carpeta existe, pero falta config.txt en: {path}", text_color=AMBER
            )
        else:
            self.apo_status_label.configure(
                text=(
                    f"Equalizer APO no detectado en: {path}. "
                    "Instálalo o pulsa Examinar para elegir la carpeta correcta."
                ),
                text_color=AMBER,
            )

        if include:
            self.include_status_label.configure(
                text=f"Include detectado en config.txt: {core.EQ_INCLUDE_FILE}",
                text_color=primary,
            )
        else:
            self.include_status_label.configure(
                text=(
                    f"Aún no se encontró 'Include: {core.EQ_INCLUDE_FILE}' en config.txt."
                ),
                text_color=MUTED,
            )

    # --- Acciones de interfaz -------------------------------------------

    def _current_apo_dir(self) -> Path:
        raw = self.apo_var.get().strip() if hasattr(self, "apo_var") else self.eq_state.apo_dir
        return Path(raw) if raw else core.resolve_apo_dir(self.eq_state)

    def _on_enabled_toggle(self) -> None:
        if self._loading:
            return
        self.eq_state.enabled = bool(self.enabled_var.get())
        self._refresh_values()
        self._schedule_write(immediate=True)

    def _on_band_change(self, index: int, value: float) -> None:
        if self._loading or self.eq_state.locked:
            return
        db = max(core.MIN_DB, min(core.MAX_DB, int(round(float(value)))))
        if self.eq_state.bands[index] == db:
            return
        self.eq_state.bands[index] = db
        self._refresh_values()
        self._schedule_write()

    def _on_boost_change(self, value: float) -> None:
        if self._loading or self.eq_state.locked:
            return
        db = max(0, min(core.MAX_BOOST_DB, int(round(float(value)))))
        if self.eq_state.boost_db == db:
            return
        self.eq_state.boost_db = db
        self._refresh_values()
        self._schedule_write()

    def _toggle_desc(self, index: int) -> None:
        label = self._band_desc_labels[index]
        if index in self._visible_desc:
            label.pack_forget()
            self._visible_desc.discard(index)
        else:
            label.pack(fill="x", padx=(50, 8), pady=(0, 6))
            self._visible_desc.add(index)

    def toggle_lock(self) -> None:
        self.eq_state.locked = not self.eq_state.locked
        core.save_state(self.eq_state)
        self.apply_palette()

    def reset(self) -> None:
        self.eq_state.bands = [0] * core.BAND_COUNT
        self.eq_state.boost_db = 0
        was_loading = self._loading
        self._loading = True
        self.boost_slider.set(0)
        for slider in self._band_sliders:
            slider.set(0)
        self._loading = was_loading
        self._refresh_values()
        self._schedule_write(immediate=True)

    def randomize_palette(self) -> None:
        self.eq_state.palette_index = core.random_palette_index(self.eq_state.palette_index)
        self.eq_state = self.eq_state.normalized()
        self.palette = core.palette_at(self.eq_state.palette_index)
        core.save_state(self.eq_state)
        self.apply_palette()

    # --- APO -------------------------------------------------------------

    def apply_apo_path(self) -> None:
        raw = self.apo_var.get().strip()
        if not raw:
            raw = str(core.DEFAULT_APO_DIR)
            self.apo_var.set(raw)
        self.eq_state.apo_dir = raw
        try:
            core.save_state(self.eq_state)
        except OSError as exc:
            messagebox.showerror("Ecualizador PC", f"No se pudo guardar la configuración: {exc}")
        self._schedule_write(immediate=True)

    def browse_apo_dir(self) -> None:
        current = self._current_apo_dir()
        initial = str(current) if current.is_dir() else "C:\\"
        chosen = filedialog.askdirectory(
            parent=self,
            title="Selecciona la carpeta config de Equalizer APO",
            initialdir=initial,
        )
        if chosen:
            self.apo_var.set(os.path.normpath(chosen))
            self.apply_apo_path()

    def open_apo_folder(self) -> None:
        path = self._current_apo_dir()
        if path.is_dir():
            try:
                os.startfile(str(path))  # type: ignore[attr-defined]
            except OSError as exc:
                messagebox.showerror("Ecualizador PC", f"No se pudo abrir la carpeta: {exc}")
        else:
            messagebox.showwarning(
                "Ecualizador PC",
                f"La carpeta no existe:\n{path}\n\nInstala Equalizer APO o elige otra ruta.",
            )

    def open_config_txt(self) -> None:
        config_file = self._current_apo_dir() / "config.txt"
        if config_file.is_file():
            try:
                os.startfile(str(config_file))  # type: ignore[attr-defined]
            except OSError as exc:
                messagebox.showerror("Ecualizador PC", f"No se pudo abrir config.txt: {exc}")
        else:
            messagebox.showwarning(
                "Ecualizador PC", f"No se encontró config.txt en:\n{config_file.parent}"
            )

    def copy_include(self) -> None:
        line = f"Include: {core.EQ_INCLUDE_FILE}"
        self.clipboard_clear()
        self.clipboard_append(line)
        self.update_idletasks()
        if hasattr(self, "include_status_label"):
            self.include_status_label.configure(
                text=f"Copiado al portapapeles: {line}",
                text_color=self.palette["primary"],
            )

    # --- Escritura de configuración -------------------------------------

    def _schedule_write(self, immediate: bool = False) -> None:
        if self._write_job is not None:
            try:
                self.after_cancel(self._write_job)
            except Exception:
                pass
            self._write_job = None
        if immediate:
            self._write_all()
        else:
            self._write_job = self.after(70, self._debounced_write)

    def _debounced_write(self) -> None:
        self._write_job = None
        self._write_all()

    def _write_all(self) -> None:
        try:
            core.save_state(self.eq_state)
            state_error = None
        except OSError as exc:
            state_error = f"No se pudo guardar la configuración: {exc}"

        path = self._current_apo_dir()
        if not path.is_dir():
            self._refresh_apo_status(error=state_error)
            return

        try:
            core.write_eq_config(self.eq_state, path)
            write_error = None
        except OSError as exc:
            write_error = f"No se pudo escribir {core.EQ_INCLUDE_FILE} en {path}: {exc}"
        self._refresh_apo_status(error=state_error or write_error)

    # --- Actualizaciones -------------------------------------------------

    def check_updates(self) -> None:
        if self._checking_update:
            return
        self._checking_update = True
        self.update_btn.configure(state="disabled", text="Buscando…")
        self.download_btn.pack_forget()
        self.update_status_label.configure(
            text="Consultando GitHub…", text_color=MUTED
        )
        threading.Thread(target=self._update_worker, daemon=True).start()

    def _update_worker(self) -> None:
        try:
            info = core.check_for_update()
        except Exception as exc:
            info = core.UpdateInfo(
                available=False,
                has_exe=False,
                version="",
                download_url=None,
                message=f"No se pudo consultar GitHub: {exc}",
            )
        self._post(lambda: self._show_update(info))

    def _show_update(self, info: core.UpdateInfo) -> None:
        self._checking_update = False
        self.update_btn.configure(state="normal", text="Buscar actualización")
        if info.available:
            color = self.palette["primary"]
        elif info.has_exe:
            color = MUTED
        else:
            color = AMBER
        self.update_status_label.configure(text=info.message, text_color=color)
        self._download_url = info.download_url
        if info.available:
            self.download_btn.pack(fill="x", pady=(8, 0))
        else:
            self.download_btn.pack_forget()

    def _open_download(self) -> None:
        if self._download_url:
            webbrowser.open(self._download_url)

    # --- Sistema: bandeja y auto-inicio ----------------------------------

    def _on_tray_toggle(self) -> None:
        if self._loading:
            return
        self.eq_state.minimize_to_tray = bool(self.tray_var.get())
        try:
            core.save_state(self.eq_state)
        except OSError:
            pass

    def _on_autostart_toggle(self) -> None:
        if self._loading:
            return
        enabled = bool(self.autostart_var.get())
        try:
            set_autostart(enabled)
        except Exception as exc:
            self.autostart_var.set(not enabled)
            messagebox.showerror(
                "Ecualizador PC", f"No se pudo configurar el auto-inicio: {exc}"
            )
            return
        self.eq_state.autostart = enabled
        try:
            core.save_state(self.eq_state)
        except OSError:
            pass

    def _post_init(self) -> None:
        self._write_all()
        self._start_tray()
        if self._start_minimized and self._tray is not None:
            self.withdraw()

    def _start_tray(self) -> None:
        try:
            tray = TrayController(
                self.palette,
                on_show=lambda: self._post(self.show_window),
                on_palette=lambda: self._post(self.randomize_palette),
                on_quit=lambda: self._post(self.quit_app),
            )
            tray.start()
            self._tray = tray
        except Exception:
            self._tray = None

    def show_window(self) -> None:
        if self._closing:
            return
        self.deiconify()
        self.lift()
        try:
            self.focus_force()
        except Exception:
            pass

    def on_close(self) -> None:
        if self.eq_state.minimize_to_tray and self._tray is not None:
            self.withdraw()
            return
        self.quit_app()

    def quit_app(self) -> None:
        if self._closing:
            return
        self._closing = True
        if self._write_job is not None:
            try:
                self.after_cancel(self._write_job)
            except Exception:
                pass
            self._write_job = None
        try:
            core.save_state(self.eq_state)
            path = self._current_apo_dir()
            if path.is_dir():
                core.write_eq_config(self.eq_state, path)
        except Exception:
            pass
        if self._tray is not None:
            self._tray.stop()
            self._tray = None
        try:
            self.destroy()
        except Exception:
            pass

    # --- Cola de eventos desde hilos secundarios -------------------------

    def _post(self, callback: Callable[[], None]) -> None:
        self._ui_queue.put(callback)

    def _poll_queue(self) -> None:
        try:
            while True:
                callback = self._ui_queue.get_nowait()
                try:
                    callback()
                except Exception:
                    pass
        except queue.Empty:
            pass
        if not self._closing:
            try:
                self.after(80, self._poll_queue)
            except Exception:
                pass


def main() -> None:
    parser = argparse.ArgumentParser(description="Ecualizador PC para Equalizer APO")
    parser.add_argument("--minimized", action="store_true", help="Iniciar en la bandeja del sistema")
    args, _unknown = parser.parse_known_args()

    ctk.set_appearance_mode("dark")
    ctk.set_default_color_theme("dark-blue")

    app = EqualizerPCApp(start_minimized=args.minimized)
    app.mainloop()


if __name__ == "__main__":
    main()
