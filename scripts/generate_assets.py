#!/usr/bin/env python3
"""Generate RivalsCraft textures, geo models, sounds, gun pack and resource pack."""
from __future__ import annotations

import json
import math
import os
import shutil
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path("/workspace")
REFS = Path("/tmp/rivals-refs")
MOD_ASSETS = ROOT / "src/main/resources/assets/rivalscraft"
MOD_DATA = ROOT / "src/main/resources/data/rivalscraft"
GUNPACK = ROOT / "gunpack"
RESPACK = ROOT / "resourcepack"
NS = "rivalscraft"

PAL = {
    "bg": (12, 14, 18, 230),
    "panel": (18, 22, 28, 235),
    "panel_sel": (36, 44, 56, 250),
    "gold": (232, 196, 92, 255),
    "white": (245, 247, 250, 255),
    "muted": (160, 168, 178, 255),
    "red": (220, 70, 70, 255),
    "blue": (70, 140, 230, 255),
    "green": (80, 190, 110, 255),
    "ar_body": (232, 160, 74, 255),
    "ar_dark": (36, 40, 48, 255),
    "snp_body": (74, 168, 74, 255),
    "snp_dark": (40, 46, 52, 255),
    "pis": (72, 86, 98, 255),
    "pis_dark": (32, 38, 46, 255),
    "skin": (224, 176, 128, 255),
    "grenade": (36, 128, 64, 255),
    "collar": (220, 180, 40, 255),
    "metal": (70, 76, 86, 255),
    "black": (18, 20, 24, 255),
    "glass": (140, 180, 210, 255),
}


def ensure(p: Path) -> Path:
    p.parent.mkdir(parents=True, exist_ok=True)
    return p


def save(im: Image.Image, path: Path) -> None:
    ensure(path)
    im.save(path, "PNG")


def rounded_rect(draw, xy, r, fill, outline=None, width=1):
    draw.rounded_rectangle(xy, radius=r, fill=fill, outline=outline, width=width)


def load_ref(name: str) -> Image.Image:
    png = REFS / f"{name}.png"
    if png.exists():
        return Image.open(png).convert("RGBA")
    webp = REFS / f"{name}.webp"
    return Image.open(webp).convert("RGBA")


def fit_icon(src: Image.Image, size: int, pad: int = 4) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    inner = size - pad * 2
    img = src.copy()
    img.thumbnail((inner, inner), Image.Resampling.LANCZOS)
    x = (size - img.width) // 2
    y = (size - img.height) // 2
    canvas.paste(img, (x, y), img)
    return canvas


def slot_bg(selected: bool, size: int = 64) -> Image.Image:
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    fill = PAL["panel_sel"] if selected else PAL["panel"]
    outline = PAL["gold"] if selected else (70, 78, 90, 220)
    rounded_rect(d, (1, 1, size - 2, size - 2), 10, fill, outline, 2)
    if selected:
        d.rounded_rectangle((4, 4, size - 5, size - 5), radius=8, outline=(255, 220, 120, 80), width=1)
    return im


def panel(w, h, radius=12, fill=None, outline=None) -> Image.Image:
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    rounded_rect(d, (1, 1, w - 2, h - 2), radius, fill or PAL["panel"], outline or (80, 88, 100, 200), 2)
    return im


def circle_frame(size=48) -> Image.Image:
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((1, 1, size - 2, size - 2), fill=(16, 18, 22, 255), outline=PAL["gold"], width=2)
    return im


def font(size: int):
    for p in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def draw_text_centered(draw, xy, text, size, fill):
    f = font(size)
    bbox = draw.textbbox((0, 0), text, font=f)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    draw.text((xy[0] - tw / 2, xy[1] - th / 2), text, font=f, fill=fill)


def atlas() -> Image.Image:
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cells = [
        ((0, 0), PAL["ar_dark"]),
        ((32, 0), PAL["ar_body"]),
        ((64, 0), PAL["snp_body"]),
        ((96, 0), PAL["pis"]),
        ((0, 32), PAL["collar"]),
        ((32, 32), PAL["skin"]),
        ((64, 32), PAL["glass"]),
        ((96, 32), PAL["black"]),
        ((0, 64), PAL["grenade"]),
        ((32, 64), PAL["metal"]),
        ((64, 64), PAL["pis_dark"]),
        ((96, 64), PAL["snp_dark"]),
        ((0, 96), (210, 210, 220, 255)),
        ((32, 96), (90, 50, 30, 255)),
        ((64, 96), (255, 180, 60, 255)),
        ((96, 96), (40, 44, 52, 255)),
    ]
    for (x, y), c in cells:
        d.rectangle((x, y, x + 31, y + 31), fill=c)
        d.rectangle((x, y, x + 31, y + 8), fill=tuple(min(255, v + 28) if i < 3 else v for i, v in enumerate(c)))
        d.rectangle((x, y + 24, x + 31, y + 31), fill=tuple(max(0, v - 28) if i < 3 else v for i, v in enumerate(c)))
    return im


def uv_face(u, v, w=16, h=16):
    return {"uv": [u, v], "uv_size": [w, h]}


def cube(origin, size, u, v, w=16, h=16):
    return {
        "origin": [round(x, 4) for x in origin],
        "size": [round(x, 4) for x in size],
        "uv": {
            "north": uv_face(u, v, w, h),
            "east": uv_face(u, v, w, h),
            "south": uv_face(u, v, w, h),
            "west": uv_face(u, v, w, h),
            "up": uv_face(u, v, w, min(w, h)),
            "down": uv_face(u, v + 8, w, min(w, h)),
        },
    }


def bone(name, parent=None, pivot=(0, 0, 0), cubes=None, rotation=None):
    b = {"name": name, "pivot": list(pivot)}
    if parent:
        b["parent"] = parent
    if rotation:
        b["rotation"] = list(rotation)
    if cubes:
        b["cubes"] = cubes
    return b


def locator_bones():
    return [
        bone("camera", pivot=(0.8, 9, 16)),
        bone("iron_view", pivot=(0, 6.2, 14)),
        bone("idle_view", pivot=(0.7, 8.2, 15), rotation=(0, 0, -4)),
        bone("positioning", pivot=(0, 0, 0)),
        bone("thirdperson_hand", parent="positioning", pivot=(0, 4, 0)),
        bone("ground", parent="positioning", pivot=(0, -2, 0)),
        bone("fixed", parent="positioning", pivot=(0, 4, 0), rotation=(0, 90, 0)),
        bone("constraint", parent="root", pivot=(0, 5, 0)),
        bone("shell", parent="root", pivot=(-1.2, 5.4, 1)),
        bone("scope_pos", parent="root", pivot=(0, 7.4, 2)),
        bone("muzzle_flash", parent="root", pivot=(0, 5.2, -18)),
    ]


def geo(identifier, bones, tw=128, th=128):
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": identifier,
                    "texture_width": tw,
                    "texture_height": th,
                    "visible_bounds_width": 6,
                    "visible_bounds_height": 3,
                    "visible_bounds_offset": [0, 0.5, 0],
                },
                "bones": bones,
            }
        ],
    }


def assault_geo():
    # Orange bullpup-style AR, muzzle -Z
    body = PAL["ar_body"]
    bones = [
        bone("root", pivot=(0, 4, 2)),
        bone("righthand", parent="root", pivot=(4, 4.2, 3)),
        bone("righthand_pos", parent="righthand", pivot=(4, 4.2, 3)),
        bone("lefthand", parent="root", pivot=(-2.5, 4.5, -4)),
        bone("lefthand_pos", parent="lefthand", pivot=(-2.5, 4.5, -4)),
        bone(
            "receiver",
            parent="root",
            pivot=(0, 5, 0),
            cubes=[
                cube((-1.6, 3.6, -6), (3.2, 3.2, 12), 32, 0),
                cube((-1.4, 3.2, 4), (2.8, 3.6, 5), 32, 0),
                cube((-1.1, 2.0, 5.5), (2.2, 2.4, 2.4), 0, 0),  # mag
            ],
        ),
        bone(
            "barrel",
            parent="root",
            pivot=(0, 5.4, -6),
            cubes=[
                cube((-0.7, 4.7, -16), (1.4, 1.4, 10), 0, 0),
                cube((-0.95, 4.45, -18), (1.9, 1.9, 2.4), 96, 32),
            ],
        ),
        bone(
            "stock",
            parent="root",
            pivot=(0, 5, 8),
            cubes=[
                cube((-1.2, 3.8, 8.5), (2.4, 2.6, 5), 32, 0),
                cube((-0.7, 2.6, 11.5), (1.4, 2.0, 1.6), 0, 0),
            ],
        ),
        bone(
            "optic",
            parent="root",
            pivot=(0, 7, -1),
            cubes=[
                cube((-0.55, 6.7, -3.2), (1.1, 1.6, 4.4), 96, 32),
                cube((-0.7, 7.5, -2.4), (1.4, 1.2, 2.4), 64, 32),
            ],
        ),
        bone("magazine", parent="root", pivot=(0, 2.2, 6.2), cubes=[cube((-0.9, 0.4, 5.2), (1.8, 2.4, 2.2), 0, 0)]),
        bone("trigger", parent="root", pivot=(0, 3.4, 4), cubes=[cube((-0.25, 2.7, 3.6), (0.5, 1.0, 0.7), 96, 32)]),
        bone("muzzle_flash", parent="barrel", pivot=(0, 5.4, -18)),
    ]
    bones += locator_bones()
    return geo("geometry.rivalscraft.assault_rifle", bones)


def sniper_geo():
    bones = [
        bone("root", pivot=(0, 4, 2)),
        bone("righthand", parent="root", pivot=(3.5, 3.8, 4)),
        bone("righthand_pos", parent="righthand", pivot=(3.5, 3.8, 4)),
        bone("lefthand", parent="root", pivot=(-1.8, 4.2, -6)),
        bone("lefthand_pos", parent="lefthand", pivot=(-1.8, 4.2, -6)),
        bone(
            "stock",
            parent="root",
            pivot=(0, 4.4, 6),
            cubes=[
                cube((-1.3, 2.6, 2), (2.6, 3.6, 10), 64, 0),
                cube((-0.9, 1.6, 8), (1.8, 1.6, 3.2), 96, 64),
            ],
        ),
        bone(
            "receiver",
            parent="root",
            pivot=(0, 5, 1),
            cubes=[cube((-1.1, 4.2, -4), (2.2, 2.2, 8), 96, 64)],
        ),
        bone(
            "barrel",
            parent="root",
            pivot=(0, 5.3, -4),
            cubes=[
                cube((-0.65, 4.65, -22), (1.3, 1.3, 18), 0, 0),
                cube((-1.05, 4.25, -24.5), (2.1, 2.1, 3), 96, 32),
            ],
        ),
        bone(
            "scope",
            parent="root",
            pivot=(0, 7.4, 1),
            cubes=[
                cube((-0.85, 6.6, -2.5), (1.7, 1.7, 7), 96, 32),
                cube((-1.05, 6.4, -3.3), (2.1, 2.1, 1.4), 64, 32),
                cube((-1.05, 6.4, 4.0), (2.1, 2.1, 1.4), 64, 32),
                cube((-0.45, 5.8, 0.4), (0.9, 1.0, 1.4), 32, 64),
            ],
        ),
        bone("magazine", parent="root", pivot=(0, 3, 2), cubes=[cube((-0.8, 1.6, 0.8), (1.6, 2.6, 2.0), 96, 64)]),
        bone("trigger", parent="root", pivot=(0, 3.2, 3.2), cubes=[cube((-0.22, 2.4, 2.9), (0.44, 1.0, 0.6), 96, 32)]),
        bone("bolt", parent="root", pivot=(1.2, 5.6, 1.5), cubes=[cube((1.0, 5.2, 0.2), (1.4, 0.6, 0.6), 32, 64)]),
        bone("muzzle_flash", parent="barrel", pivot=(0, 5.3, -24.5)),
    ]
    bones += locator_bones()
    return geo("geometry.rivalscraft.sniper_rifle", bones)


def pistol_geo():
    bones = [
        bone("root", pivot=(0, 4, 2)),
        bone("righthand", parent="root", pivot=(3.2, 3.2, 1.5)),
        bone("righthand_pos", parent="righthand", pivot=(3.2, 3.2, 1.5)),
        bone("lefthand", parent="root", pivot=(-2.4, 3.6, 0.6)),
        bone("lefthand_pos", parent="lefthand", pivot=(-2.4, 3.6, 0.6)),
        bone(
            "frame",
            parent="root",
            pivot=(0, 4, 0),
            cubes=[
                cube((-0.85, 3.4, -3.6), (1.7, 1.7, 7.2), 96, 0),
                cube((-0.75, 1.0, 1.6), (1.5, 2.8, 2.0), 64, 64),  # grip
                cube((-0.95, 0.4, 1.5), (1.9, 0.7, 2.2), 64, 64),
            ],
        ),
        bone(
            "slide",
            parent="root",
            pivot=(0, 5.1, -0.4),
            cubes=[
                cube((-0.95, 4.6, -4.0), (1.9, 1.5, 7.6), 96, 0),
                cube((-0.55, 5.8, -3.6), (1.1, 0.6, 1.2), 96, 32),
                cube((-0.35, 5.7, 2.8), (0.7, 0.5, 0.5), 96, 96),
            ],
        ),
        bone("barrel", parent="root", pivot=(0, 4.8, -4), cubes=[cube((-0.45, 4.35, -5.6), (0.9, 0.9, 2.2), 96, 32)]),
        bone("magazine", parent="root", pivot=(0, 1.4, 2.4), cubes=[cube((-0.6, 0.2, 1.7), (1.2, 2.0, 1.6), 64, 64)]),
        bone("trigger", parent="root", pivot=(0, 3.0, 1.0), cubes=[cube((-0.2, 2.4, 0.7), (0.4, 0.9, 0.5), 96, 32)]),
        bone("muzzle_flash", parent="barrel", pivot=(0, 4.8, -5.6)),
    ]
    bones += locator_bones()
    return geo("geometry.rivalscraft.handgun", bones)


def write_json(path: Path, data):
    ensure(path)
    with path.open("w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def animation(kind: str) -> dict:
    idle_rot = [0, 0, 0]
    shoot_kick = [6, 0, 0] if kind != "pistol" else [8, 0, 1]
    reload_drop = [-12, 0, 8]
    data = {
        "format_version": "1.8.0",
        "animations": {
            "static_idle": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "root": {"rotation": idle_rot, "position": [0, 0, 0]},
                    "lefthand": {"rotation": [0, 0, 0]},
                    "righthand": {"rotation": [0, 0, 0]},
                },
            },
            "draw": {
                "animation_length": 0.35,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [25, 0, 12], "0.2": [-2, 0, -2], "0.35": [0, 0, 0]},
                        "position": {"0.0": [0, -4, 2], "0.35": [0, 0, 0]},
                    }
                },
            },
            "put_away": {
                "animation_length": 0.3,
                "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "0.3": [20, 0, 10]}, "position": {"0.3": [0, -3, 1]}}},
            },
            "shoot": {
                "animation_length": 0.16,
                "bones": shoot_bones(kind, shoot_kick),
            },
            "reload_tactical": {
                "animation_length": 1.6,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.3": reload_drop, "1.6": [0, 0, 0]}},
                    "magazine": {
                        "position": {"0.15": [0, 0, 0], "0.4": [0, -6, 0], "0.9": [0, -6, 0], "1.2": [0, 0, 0]}
                    },
                    "lefthand": {"rotation": {"0.3": [20, 0, -15], "1.2": [0, 0, 0]}},
                },
            },
            "reload_empty": {
                "animation_length": 2.0,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.35": reload_drop, "2.0": [0, 0, 0]}},
                    "magazine": {
                        "position": {"0.2": [0, 0, 0], "0.5": [0, -7, 0], "1.1": [0, -7, 0], "1.45": [0, 0, 0]}
                    },
                },
            },
            "inspect": {
                "animation_length": 2.4,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.5": [12, 25, 8],
                            "1.4": [-8, -18, -6],
                            "2.4": [0, 0, 0],
                        }
                    }
                },
            },
            "inspect_empty": {
                "animation_length": 2.4,
                "bones": {"root": {"rotation": {"0.5": [10, 20, 6], "2.4": [0, 0, 0]}}},
            },
        },
    }
    if kind == "sniper":
        data["animations"]["bolt"] = {
            "animation_length": 0.7,
            "bones": {
                "bolt": {
                    "rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, -70], "0.4": [0, 0, -70], "0.7": [0, 0, 0]},
                    "position": {"0.2": [0, 0, 1.6], "0.45": [0, 0, 0]},
                }
            },
        }
    return data


def shoot_bones(kind, shoot_kick):
    bones = {
        "root": {
            "rotation": {"0.0": [0, 0, 0], "0.04": shoot_kick, "0.16": [0, 0, 0]},
            "position": {"0.04": [0, 0, 0.8], "0.16": [0, 0, 0]},
        }
    }
    if kind == "pistol":
        bones["slide"] = {"position": {"0.0": [0, 0, 0], "0.05": [0, 0, 1.4], "0.16": [0, 0, 0]}}
    return bones


def gun_index(name, gtype, sort):
    return {
        "name": f"rivalscraft.gun.{name}.name",
        "display": f"rivalscraft:{name}_display",
        "data": f"rivalscraft:{name}_data",
        "tooltip": f"rivalscraft.gun.{name}.desc",
        "type": gtype,
        "sort": sort,
    }


def recoil(pitch, yaw):
    return {
        "pitch": [{"time": t, "value": [v, v]} for t, v in pitch],
        "yaw": [{"time": t, "value": [a, b]} for t, a, b in yaw],
    }


def ar_data():
    return {
        "ammo": "tacz:556x45",
        "ammo_amount": 30,
        "bolt": "closed_bolt",
        "rpm": 720,
        "bullet": {
            "life": 0.8,
            "bullet_amount": 1,
            "damage": 8,
            "speed": 260,
            "gravity": 0.12,
            "knockback": 0,
            "friction": 0.018,
            "ignite": False,
            "pierce": 1,
            "tracer_count_interval": 0,
            "extra_damage": {
                "armor_ignore": 0.15,
                "head_shot_multiplier": 1.5,
                "damage_adjust": [
                    {"distance": 28, "damage": 8},
                    {"distance": 56, "damage": 6.5},
                    {"distance": "infinite", "damage": 5},
                ],
            },
        },
        "reload": {"type": "magazine", "feed": {"empty": 1.85, "tactical": 1.35}, "cooldown": {"empty": 2.15, "tactical": 1.7}},
        "draw_time": 0.32,
        "put_away_time": 0.38,
        "aim_time": 0.18,
        "sprint_time": 0.16,
        "weight": 3.4,
        "movement_speed": {"base": 0.0, "aim": -0.12, "reload": -0.08},
        "fire_mode": ["auto", "semi"],
        "recoil": recoil([(0, 0.85), (0.12, 0.85), (0.32, -0.12), (0.5, 0)], [(0, -0.28, 0.22), (0.28, 0, 0)]),
        "inaccuracy": {"stand": 1.8, "move": 3.2, "sneak": 1.0, "lie": 0.5, "aim": 0.18},
        "can_slide": True,
    }


def sniper_data():
    return {
        "ammo": "tacz:338",
        "ammo_amount": 5,
        "bolt": "manual_action",
        "rpm": 160,
        "bolt_action_time": 0.85,
        "bullet": {
            "life": 1.0,
            "bullet_amount": 1,
            "damage": 22,
            "speed": 520,
            "gravity": 0.1,
            "knockback": 0.15,
            "friction": 0.01,
            "ignite": False,
            "pierce": 3,
            "tracer_count_interval": 0,
            "extra_damage": {
                "armor_ignore": 0.45,
                "head_shot_multiplier": 2.0,
                "damage_adjust": [
                    {"distance": 80, "damage": 22},
                    {"distance": 140, "damage": 18},
                    {"distance": "infinite", "damage": 14},
                ],
            },
        },
        "reload": {"type": "magazine", "feed": {"empty": 2.6, "tactical": 2.0}, "cooldown": {"empty": 3.0, "tactical": 2.25}},
        "draw_time": 0.4,
        "put_away_time": 0.5,
        "aim_time": 0.28,
        "sprint_time": 0.22,
        "weight": 6.2,
        "movement_speed": {"base": -0.04, "aim": -0.35, "reload": -0.18},
        "fire_mode": ["semi"],
        "recoil": recoil([(0, 3.2), (0.1, 2.4), (0.35, -0.4), (0.7, 0)], [(0, -0.6, -0.2), (0.4, 0, 0)]),
        "inaccuracy": {"stand": 4.5, "move": 6.0, "sneak": 2.5, "lie": 1.8, "aim": 0.04},
        "can_slide": False,
        "allow_attachment_types": ["scope"],
    }


def pistol_data():
    return {
        "ammo": "tacz:9mm",
        "ammo_amount": 12,
        "bolt": "closed_bolt",
        "rpm": 380,
        "bullet": {
            "life": 0.7,
            "bullet_amount": 1,
            "damage": 6,
            "speed": 160,
            "gravity": 0.16,
            "knockback": 0,
            "friction": 0.025,
            "ignite": False,
            "pierce": 1,
            "tracer_count_interval": 0,
            "extra_damage": {
                "armor_ignore": 0.05,
                "head_shot_multiplier": 1.45,
                "damage_adjust": [
                    {"distance": 16, "damage": 6},
                    {"distance": 32, "damage": 4.5},
                    {"distance": "infinite", "damage": 3.5},
                ],
            },
        },
        "reload": {"type": "magazine", "feed": {"empty": 1.45, "tactical": 1.05}, "cooldown": {"empty": 1.7, "tactical": 1.35}},
        "draw_time": 0.22,
        "put_away_time": 0.25,
        "aim_time": 0.12,
        "sprint_time": 0.08,
        "weight": 1.1,
        "movement_speed": {"base": 0.02, "aim": 0.0, "reload": 0.0},
        "fire_mode": ["semi"],
        "recoil": recoil([(0, 1.1), (0.08, 1.1), (0.22, 0.1), (0.32, 0)], [(0, -0.4, 0.4), (0.22, 0, 0)]),
        "inaccuracy": {"stand": 1.6, "move": 2.2, "sneak": 1.1, "lie": 0.7, "aim": 0.22},
        "can_slide": True,
    }


def display(name, kind):
    sounds = {
        "shoot": f"rivalscraft:{name}/shoot",
        "shoot_3p": f"rivalscraft:{name}/shoot",
        "draw": f"rivalscraft:{name}/draw",
        "put_away": f"rivalscraft:{name}/draw",
        "reload_tactical": f"rivalscraft:{name}/reload",
        "reload_empty": f"rivalscraft:{name}/reload",
    }
    d = {
        "model": f"rivalscraft:gun/{name}_geo",
        "texture": f"rivalscraft:gun/uv/{name}",
        "hud": f"rivalscraft:gun/hud/{name}",
        "slot": f"rivalscraft:gun/slot/{name}",
        "animation": f"rivalscraft:{name}",
        "use_default_animation": "pistol" if kind == "pistol" else "rifle",
        "third_person_animation": "default",
        "transform": {"scale": {"thirdperson": [0.6, 0.6, 0.6], "ground": [0.6, 0.6, 0.6], "fixed": [1.2, 1.2, 1.2]}},
        "iron_zoom": 2.8 if kind == "sniper" else (1.25 if kind == "rifle" else 1.15),
        "model_fov": 60,
        "zoom_model_fov": 28 if kind == "sniper" else 42,
        "muzzle_flash": {"type": "renew", "scale": 0.9 if kind == "sniper" else 0.55},
        "sounds": sounds,
        "offhand_show": {"pos": [3, 16, 2], "rotate": [0, 0, 50], "scale": [0.5, 0.5, 0.5]},
        "hotbar_show": {"0": {"pos": [-3, 16, 2], "rotate": [-180, 0, 110], "scale": [0.5, 0.5, 0.5]}},
    }
    return d


def item_model_generated(texture: str):
    return {"parent": "minecraft:item/generated", "textures": {"layer0": texture}}


def mc_cube(from_, to, u, v):
    return {
        "from": from_,
        "to": to,
        "faces": {
            s: {"uv": [u, v, u + 4, v + 4], "texture": "#0"}
            for s in ("north", "south", "east", "west", "up", "down")
        },
    }


def item_model_3d(elements):
    return {
        "parent": "minecraft:item/handheld",
        "textures": {"0": "rivalscraft:item/uv_atlas", "particle": "rivalscraft:item/uv_atlas"},
        "display": {
            "thirdperson_righthand": {"rotation": [0, 90, -35], "translation": [0, 4, 1.5], "scale": [0.85, 0.85, 0.85]},
            "thirdperson_lefthand": {"rotation": [0, -90, 35], "translation": [0, 4, 1.5], "scale": [0.85, 0.85, 0.85]},
            "firstperson_righthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "firstperson_lefthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "gui": {"rotation": [20, 135, 0], "scale": [0.85, 0.85, 0.85]},
            "fixed": {"rotation": [0, 90, 0], "scale": [0.8, 0.8, 0.8]},
        },
        "elements": elements,
    }


def write_wav(path: Path, samples, rate=22050):
    ensure(path)
    with wave.open(str(path), "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        frames = b"".join(struct.pack("<h", max(-32767, min(32767, int(s * 32767)))) for s in samples)
        w.writeframes(frames)


def synth(kind: str, duration=0.35, rate=22050):
    n = int(rate * duration)
    out = []
    for i in range(n):
        t = i / rate
        env = math.exp(-t * 8)
        if kind == "shoot_ar":
            noise = (hash((i, 3)) % 1000 / 500 - 1)
            s = env * (0.45 * math.sin(2 * math.pi * 180 * t) + 0.25 * math.sin(2 * math.pi * 90 * t) + 0.3 * noise)
        elif kind == "shoot_sniper":
            noise = (hash((i, 7)) % 1000 / 500 - 1)
            s = math.exp(-t * 4) * (0.6 * math.sin(2 * math.pi * 90 * t) + 0.4 * noise)
        elif kind == "shoot_pistol":
            noise = (hash((i, 11)) % 1000 / 500 - 1)
            s = env * (0.4 * math.sin(2 * math.pi * 220 * t) + 0.35 * noise)
        elif kind == "reload":
            s = math.exp(-((t - 0.08) ** 2) * 80) * 0.4 * math.sin(2 * math.pi * 420 * t) + math.exp(
                -((t - 0.22) ** 2) * 70
            ) * 0.35 * math.sin(2 * math.pi * 180 * t)
        elif kind == "draw":
            s = math.exp(-t * 10) * 0.25 * ((hash(i) % 1000 / 500 - 1) * 0.5 + math.sin(2 * math.pi * 140 * t))
        elif kind == "slide":
            noise = (hash((i, 13)) % 1000 / 500 - 1)
            s = math.exp(-t * 3) * 0.35 * (noise * 0.7 + math.sin(2 * math.pi * 60 * t) * 0.3)
        elif kind == "punch":
            s = math.exp(-t * 18) * 0.55 * ((hash((i, 17)) % 1000 / 500 - 1) + 0.3 * math.sin(2 * math.pi * 70 * t))
        elif kind == "explode":
            noise = (hash((i, 19)) % 1000 / 500 - 1)
            s = math.exp(-t * 3.5) * 0.7 * noise + math.exp(-t * 6) * 0.3 * math.sin(2 * math.pi * 50 * t)
        elif kind == "throw":
            s = math.exp(-t * 12) * 0.3 * math.sin(2 * math.pi * 300 * t * (1 + t))
        elif kind == "ui":
            s = math.exp(-t * 20) * 0.28 * math.sin(2 * math.pi * 880 * t)
        elif kind == "score":
            s = math.exp(-t * 6) * 0.35 * math.sin(2 * math.pi * (520 + 200 * t) * t)
        elif kind == "win":
            s = math.exp(-t * 2) * 0.4 * (
                math.sin(2 * math.pi * 523 * t) + 0.5 * math.sin(2 * math.pi * 659 * t) + 0.35 * math.sin(2 * math.pi * 784 * t)
            )
        elif kind == "lose":
            s = math.exp(-t * 2.2) * 0.35 * (math.sin(2 * math.pi * 196 * t) + 0.5 * math.sin(2 * math.pi * 147 * t))
        elif kind == "countdown":
            s = math.exp(-t * 8) * 0.4 * math.sin(2 * math.pi * 660 * t)
        else:
            s = 0
        out.append(max(-1, min(1, s)))
    return out, rate


def wav_to_ogg(wav: Path, ogg: Path):
    ensure(ogg)
    subprocess.check_call(
        ["ffmpeg", "-y", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "4", str(ogg)],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )


def make_sounds():
    mapping = {
        "shoot_ar": 0.28,
        "shoot_sniper": 0.55,
        "shoot_pistol": 0.22,
        "reload": 0.4,
        "draw": 0.25,
        "slide": 0.55,
        "punch": 0.22,
        "explode": 0.9,
        "throw": 0.3,
        "ui": 0.12,
        "score": 0.35,
        "win": 1.2,
        "lose": 1.1,
        "countdown": 0.25,
    }
    tmp = Path(tempfile.mkdtemp())
    files = {}
    for kind, dur in mapping.items():
        samples, rate = synth(kind, dur)
        wav = tmp / f"{kind}.wav"
        write_wav(wav, samples, rate)
        files[kind] = wav
    return files


def copy_ogg(wav, dest):
    wav_to_ogg(wav, dest)


def hud_textures(out: Path):
    save(panel(256, 48, 14), out / "hud/scoreboard.png")
    save(panel(72, 48, 12), out / "hud/score_chip.png")
    save(circle_frame(64), out / "hud/head_frame.png")
    save(panel(160, 40, 10, PAL["panel"], PAL["gold"]), out / "hud/countdown.png")
    save(panel(320, 140, 16), out / "hud/result.png")
    save(slot_bg(False, 64), out / "hud/slot.png")
    save(slot_bg(True, 64), out / "hud/slot_selected.png")
    save(panel(220, 36, 8, (10, 12, 16, 200)), out / "hud/ammo.png")
    # crosshair
    ch = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(ch)
    d.rectangle((7, 2, 8, 5), fill=PAL["white"])
    d.rectangle((7, 10, 8, 13), fill=PAL["white"])
    d.rectangle((2, 7, 5, 8), fill=PAL["white"])
    d.rectangle((10, 7, 13, 8), fill=PAL["white"])
    save(ch, out / "hud/crosshair.png")
    # separator
    sep = Image.new("RGBA", (32, 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(sep)
    d.rectangle((4, 3, 28, 5), fill=PAL["muted"])
    save(sep, out / "hud/separator.png")
    # victory / defeat banners
    for name, color, label in (("victory", PAL["gold"], "VICTORY"), ("defeat", PAL["red"], "DEFEAT")):
        im = panel(384, 96, 18, PAL["bg"], color)
        d = ImageDraw.Draw(im)
        draw_text_centered(d, (192, 48), label, 36, color)
        save(im, out / f"hud/{name}.png")


def mc_item_models():
    # Fallback 3D-ish models using atlas UVs
    ar = item_model_3d(
        [
            mc_cube([7, 7, 1], [9, 9, 14], 8, 0),
            mc_cube([7.2, 7.4, -4], [8.8, 8.6, 2], 0, 0),
            mc_cube([7.3, 5.5, 10], [8.7, 7.5, 12], 0, 0),
        ]
    )
    sn = item_model_3d(
        [
            mc_cube([7, 7, 0], [9, 9, 16], 16, 0),
            mc_cube([7.3, 7.3, -8], [8.7, 8.7, 1], 0, 0),
            mc_cube([7.1, 9, 6], [8.9, 10.6, 11], 16, 8),
        ]
    )
    pi = item_model_3d(
        [
            mc_cube([7.2, 8, 6], [8.8, 9.4, 13], 24, 0),
            mc_cube([7.3, 5, 10], [8.7, 8.2, 12], 16, 16),
        ]
    )
    gr = item_model_3d(
        [
            mc_cube([6.5, 6, 6.5], [9.5, 10, 9.5], 0, 16),
            mc_cube([7.2, 10, 7.2], [8.8, 11.4, 8.8], 8, 8),
            mc_cube([8.4, 9.6, 7.4], [10.4, 12.2, 8.6], 8, 16),
        ]
    )
    fi = item_model_generated("rivalscraft:item/fists")
    return {
        "assault_rifle": ar,
        "sniper_rifle": sn,
        "handgun": pi,
        "grenade": gr,
        "fists": fi,
    }


def sounds_json():
    events = {}
    def ev(name, path, vol=0.8):
        events[name] = {"category": "player", "sounds": [{"name": f"rivalscraft:{path}", "volume": vol}]}

    ev("gun.assault.shoot", "gun/assault_rifle/shoot", 0.7)
    ev("gun.assault.reload", "gun/assault_rifle/reload", 0.6)
    ev("gun.assault.draw", "gun/assault_rifle/draw", 0.5)
    ev("gun.sniper.shoot", "gun/sniper_rifle/shoot", 0.85)
    ev("gun.sniper.reload", "gun/sniper_rifle/reload", 0.6)
    ev("gun.sniper.draw", "gun/sniper_rifle/draw", 0.5)
    ev("gun.handgun.shoot", "gun/handgun/shoot", 0.65)
    ev("gun.handgun.reload", "gun/handgun/reload", 0.55)
    ev("gun.handgun.draw", "gun/handgun/draw", 0.5)
    ev("slide", "player/slide", 0.55)
    ev("punch", "player/punch", 0.7)
    ev("grenade.throw", "grenade/throw", 0.6)
    ev("grenade.explode", "grenade/explode", 0.9)
    ev("ui.click", "ui/click", 0.4)
    ev("ui.score", "ui/score", 0.55)
    ev("ui.win", "ui/win", 0.7)
    ev("ui.lose", "ui/lose", 0.7)
    ev("ui.countdown", "ui/countdown", 0.6)
    return events


def lang():
    return {
        "itemGroup.rivalscraft": "RivalsCraft Experience",
        "item.rivalscraft.fists": "Fists",
        "item.rivalscraft.grenade": "Grenade",
        "item.rivalscraft.assault_rifle": "Assault Rifle",
        "item.rivalscraft.sniper_rifle": "Sniper Rifle",
        "item.rivalscraft.handgun": "Handgun",
        "key.categories.rivalscraft": "RivalsCraft Experience",
        "key.rivalscraft.slide": "Tactical Slide",
        "key.rivalscraft.slide_alt": "Tactical Slide (Alt)",
        "key.rivalscraft.slot_primary": "Primary Weapon",
        "key.rivalscraft.slot_secondary": "Secondary Weapon",
        "key.rivalscraft.slot_melee": "Melee",
        "key.rivalscraft.slot_utility": "Utility",
        "key.rivalscraft.reload": "Reload",
        "key.rivalscraft.loadout": "Primary Loadout",
        "rivalscraft.gun.assault_rifle.name": "Rivals Assault Rifle",
        "rivalscraft.gun.sniper_rifle.name": "Rivals Sniper Rifle",
        "rivalscraft.gun.handgun.name": "Rivals Handgun",
        "rivalscraft.gun.assault_rifle.desc": "Primary automatic rifle for RivalsCraft matches.",
        "rivalscraft.gun.sniper_rifle.desc": "Primary bolt-action sniper for RivalsCraft matches.",
        "rivalscraft.gun.handgun.desc": "Secondary pistol for RivalsCraft matches.",
        "pack.rivalscraft.gunpack.name": "RivalsCraft Experience Gun Pack",
        "pack.rivalscraft.gunpack.desc": "RIVALS-inspired assault rifle, sniper and handgun for TaCZ 1.1.4+.",
        "commands.rivalscraft.match.started": "RivalsCraft match started: %s vs %s",
        "commands.rivalscraft.match.ended": "RivalsCraft match ended.",
        "commands.rivalscraft.match.not_found": "No active RivalsCraft match.",
        "rivalscraft.hud.fight": "FIGHT",
        "rivalscraft.hud.victory": "VICTORY",
        "rivalscraft.hud.defeat": "DEFEAT",
        "rivalscraft.hud.round": "ROUND",
        "rivalscraft.slot.primary": "PRIMARY",
        "rivalscraft.slot.secondary": "SECONDARY",
        "rivalscraft.slot.melee": "MELEE",
        "rivalscraft.slot.utility": "UTILITY",
        "sounds.rivalscraft.slide": "Slide",
        "sounds.rivalscraft.punch": "Punch",
        "sounds.rivalscraft.grenade.explode": "Grenade explosion",
    }


def pack_mcmeta(desc: str):
    return {"pack": {"pack_format": 15, "description": desc}}


def main():
    shutil.rmtree(GUNPACK, ignore_errors=True)
    shutil.rmtree(RESPACK, ignore_errors=True)

    wavs = make_sounds()
    atlas_img = atlas()

    # --- icons from supplied art ---
    refs = {
        "assault_rifle": load_ref("ar"),
        "sniper_rifle": load_ref("sniper"),
        "handgun": load_ref("pistol"),
        "fists": load_ref("fists"),
        "grenade": load_ref("grenade"),
    }

    def place_icons(base: Path):
        for name, img in refs.items():
            save(fit_icon(img, 64, 2), base / "textures/gun/slot" / f"{name}.png")
            save(fit_icon(img, 128, 4), base / "textures/gun/hud" / f"{name}.png")
            save(fit_icon(img, 32, 1), base / "textures/item" / f"{name}.png")
        save(atlas_img, base / "textures/gun/uv/assault_rifle.png")
        save(atlas_img, base / "textures/gun/uv/sniper_rifle.png")
        save(atlas_img, base / "textures/gun/uv/handgun.png")
        save(atlas_img, base / "textures/item/uv_atlas.png")

    # --- gun pack ---
    gp_assets = GUNPACK / "assets" / NS
    gp_data = GUNPACK / "data" / NS
    write_json(GUNPACK / "gunpack.meta.json", {"namespace": NS, "dependencies": {"tacz": "[1.1.4,)"}})
    write_json(
        gp_assets / "gunpack_info.json",
        {
            "version": "1.0.0",
            "name": "pack.rivalscraft.gunpack.name",
            "desc": "pack.rivalscraft.gunpack.desc",
            "license": "All Rights Reserved",
            "authors": ["RivalsCraft"],
            "date": "2026-12-19",
            "logo": "rivalscraft:textures/pack.png",
        },
    )
    place_icons(gp_assets)
    write_json(gp_assets / "geo_models/gun/assault_rifle_geo.json", assault_geo())
    write_json(gp_assets / "geo_models/gun/sniper_rifle_geo.json", sniper_geo())
    write_json(gp_assets / "geo_models/gun/handgun_geo.json", pistol_geo())
    write_json(gp_assets / "animations/assault_rifle.animation.json", animation("rifle"))
    write_json(gp_assets / "animations/sniper_rifle.animation.json", animation("sniper"))
    write_json(gp_assets / "animations/handgun.animation.json", animation("pistol"))
    write_json(gp_assets / "display/guns/assault_rifle_display.json", display("assault_rifle", "rifle"))
    write_json(gp_assets / "display/guns/sniper_rifle_display.json", display("sniper_rifle", "sniper"))
    write_json(gp_assets / "display/guns/handgun_display.json", display("handgun", "pistol"))
    write_json(gp_data / "index/guns/assault_rifle.json", gun_index("assault_rifle", "rifle", 1))
    write_json(gp_data / "index/guns/sniper_rifle.json", gun_index("sniper_rifle", "sniper", 2))
    write_json(gp_data / "index/guns/handgun.json", gun_index("handgun", "pistol", 3))
    write_json(gp_data / "data/guns/assault_rifle_data.json", ar_data())
    write_json(gp_data / "data/guns/sniper_rifle_data.json", sniper_data())
    write_json(gp_data / "data/guns/handgun_data.json", pistol_data())
    write_json(gp_assets / "lang/en_us.json", lang())

    # tacz sounds in gun pack
    sound_map = {
        ("assault_rifle", "shoot"): "shoot_ar",
        ("assault_rifle", "reload"): "reload",
        ("assault_rifle", "draw"): "draw",
        ("sniper_rifle", "shoot"): "shoot_sniper",
        ("sniper_rifle", "reload"): "reload",
        ("sniper_rifle", "draw"): "draw",
        ("handgun", "shoot"): "shoot_pistol",
        ("handgun", "reload"): "reload",
        ("handgun", "draw"): "draw",
    }
    for (gun, act), kind in sound_map.items():
        copy_ogg(wavs[kind], gp_assets / "tacz_sounds" / gun / f"{act}.ogg")

    # pack icon
    icon = panel(128, 128, 20, PAL["panel"], PAL["gold"])
    d = ImageDraw.Draw(icon)
    draw_text_centered(d, (64, 52), "RC", 42, PAL["gold"])
    draw_text_centered(d, (64, 90), "FPS", 18, PAL["white"])
    save(icon, gp_assets / "textures/pack.png")

    # --- mod assets ---
    place_icons(MOD_ASSETS)
    hud_textures(MOD_ASSETS / "textures")
    save(atlas_img, MOD_ASSETS / "textures/item/uv_atlas.png")
    save(fit_icon(refs["fists"], 16, 0), MOD_ASSETS / "textures/item/fists.png")
    save(fit_icon(refs["grenade"], 16, 0), MOD_ASSETS / "textures/item/grenade.png")
    save(fit_icon(refs["assault_rifle"], 16, 0), MOD_ASSETS / "textures/item/assault_rifle.png")
    save(fit_icon(refs["sniper_rifle"], 16, 0), MOD_ASSETS / "textures/item/sniper_rifle.png")
    save(fit_icon(refs["handgun"], 16, 0), MOD_ASSETS / "textures/item/handgun.png")
    save(icon.resize((128, 128)), ROOT / "src/main/resources/rivalscraft.png")
    save(icon, MOD_ASSETS / "textures/pack.png")

    models = mc_item_models()
    for name, model in models.items():
        write_json(MOD_ASSETS / "models/item" / f"{name}.json", model)

    write_json(MOD_ASSETS / "sounds.json", sounds_json())
    write_json(MOD_ASSETS / "lang/en_us.json", lang())

    # mod sounds
    copy_ogg(wavs["shoot_ar"], MOD_ASSETS / "sounds/gun/assault_rifle/shoot.ogg")
    copy_ogg(wavs["reload"], MOD_ASSETS / "sounds/gun/assault_rifle/reload.ogg")
    copy_ogg(wavs["draw"], MOD_ASSETS / "sounds/gun/assault_rifle/draw.ogg")
    copy_ogg(wavs["shoot_sniper"], MOD_ASSETS / "sounds/gun/sniper_rifle/shoot.ogg")
    copy_ogg(wavs["reload"], MOD_ASSETS / "sounds/gun/sniper_rifle/reload.ogg")
    copy_ogg(wavs["draw"], MOD_ASSETS / "sounds/gun/sniper_rifle/draw.ogg")
    copy_ogg(wavs["shoot_pistol"], MOD_ASSETS / "sounds/gun/handgun/shoot.ogg")
    copy_ogg(wavs["reload"], MOD_ASSETS / "sounds/gun/handgun/reload.ogg")
    copy_ogg(wavs["draw"], MOD_ASSETS / "sounds/gun/handgun/draw.ogg")
    copy_ogg(wavs["slide"], MOD_ASSETS / "sounds/player/slide.ogg")
    copy_ogg(wavs["punch"], MOD_ASSETS / "sounds/player/punch.ogg")
    copy_ogg(wavs["throw"], MOD_ASSETS / "sounds/grenade/throw.ogg")
    copy_ogg(wavs["explode"], MOD_ASSETS / "sounds/grenade/explode.ogg")
    copy_ogg(wavs["ui"], MOD_ASSETS / "sounds/ui/click.ogg")
    copy_ogg(wavs["score"], MOD_ASSETS / "sounds/ui/score.ogg")
    copy_ogg(wavs["win"], MOD_ASSETS / "sounds/ui/win.ogg")
    copy_ogg(wavs["lose"], MOD_ASSETS / "sounds/ui/lose.ogg")
    copy_ogg(wavs["countdown"], MOD_ASSETS / "sounds/ui/countdown.ogg")

    # --- resource pack ---
    write_json(RESPACK / "pack.mcmeta", pack_mcmeta("RivalsCraft Experience — competitive FPS HUD and four-slot inventory"))
    save(icon, RESPACK / "pack.png")
    rp_assets = RESPACK / "assets" / NS
    place_icons(rp_assets)
    hud_textures(rp_assets / "textures")
    save(atlas_img, rp_assets / "textures/item/uv_atlas.png")
    for name, img in refs.items():
        save(fit_icon(img, 16, 0), rp_assets / "textures/item" / f"{name}.png")
    write_json(rp_assets / "lang/en_us.json", lang())
    # hide vanilla hotbar visually as extra (mod also cancels the overlay)
    vanilla = RESPACK / "assets/minecraft/textures/gui/widgets.png"
    # don't replace widgets entirely; provide extra rivalscraft textures only
    save(slot_bg(False, 22), rp_assets / "textures/gui/slot_small.png")
    save(slot_bg(True, 22), rp_assets / "textures/gui/slot_small_selected.png")

    bundled = ROOT / "src/main/resources/data/rivalscraft/bundled_gunpack"
    shutil.rmtree(bundled, ignore_errors=True)
    shutil.copytree(GUNPACK, bundled)

    print("Assets generated.")
    print(" gunpack:", GUNPACK)
    print(" resourcepack:", RESPACK)
    print(" mod assets:", MOD_ASSETS)
    print(" bundled:", bundled)


if __name__ == "__main__":
    main()
