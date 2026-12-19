#!/usr/bin/env python3
"""
Automated alpha-cut, enclosed interior cutout, 2px magenta despill, resize,
and dark checkerboard contact-sheet QA for Sizzle Stack 16-bit diner assets.
Also generates Play Store icon_512.png and feature_graphic_1024x500.png.
"""
from __future__ import annotations

import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance, ImageFont

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/ce2f45a0-bed5-4cc3-b784-863543b09795"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sprites")
STORE_DIR = os.path.join(REPO_ROOT, "docs", "store-assets")
CONTACT_PATH = os.path.join(ART_DIR, "scratch", "sprite_contact_sheet.png")

BACKDROPS = [
    "bg_diner_day",
    "bg_diner_midnight",
]

# target height in px (aspect preserved)
SPRITES: dict[str, int] = {
    "chef_idle": 96,
    "chef_walk_1": 96,
    "chef_walk_2": 96,
    "chef_climb_1": 96,
    "chef_climb_2": 96,
    "chef_puff": 96,
    "enemy_pretzel_1": 84,
    "enemy_pretzel_2": 84,
    "enemy_chili_1": 84,
    "enemy_chili_2": 84,
    "enemy_onion_1": 84,
    "enemy_onion_2": 84,
    "enemy_mustard_1": 84,
    "enemy_mustard_2": 84,
    "ing_bun_top": 44,
    "ing_lettuce": 32,
    "ing_patty": 32,
    "ing_cheddar": 30,
    "ing_tomato": 30,
    "ing_bun_bottom": 30,
    "prop_plate": 30,
    "prop_spice_shaker": 72,
    "pickup_milkshake": 72,
    "pickup_fries": 68,
    "pickup_sundae": 68,
    "pickup_pie": 64,
}


def find_latest(name: str) -> str:
    matches = sorted(glob.glob(os.path.join(ART_DIR, f"{name}_*.jpg")))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    return matches[-1]


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((576, 1024), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.68)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.32 * (nx * nx * 0.55 + ny * ny * 0.45), 0.52, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, target_h: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    # Interior pure-magenta pass for enclosed cutouts (pretzel loops, arm gaps, etc.)
    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 2-pixel edge despill to remove pink JPEG anti-aliasing halos
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if out.height > 0:
        nw = max(1, int(round(out.width * (target_h / float(out.height)))))
        # Keep wide ingredients crisp and properly proportioned
        if name.startswith("ing_") or name == "prop_plate":
            target_w = 176 if name != "prop_plate" else 192
            scale = min(target_w / max(1, out.width), (target_h * 1.45) / max(1, out.height))
            nw = max(1, int(round(out.width * scale)))
            nh = max(1, int(round(out.height * scale)))
            out = out.resize((nw, nh), Image.Resampling.LANCZOS)
        else:
            out = out.resize((nw, target_h), Image.Resampling.LANCZOS)
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_contact_sheet(bg_imgs: list[tuple[str, Image.Image]], spr_imgs: list[tuple[str, Image.Image]]) -> None:
    os.makedirs(os.path.dirname(CONTACT_PATH), exist_ok=True)
    cols = 6
    cell_w, cell_h = 180, 130
    spr_rows = math.ceil(len(spr_imgs) / cols)
    total_w = cols * cell_w
    total_h = 260 + spr_rows * cell_h + 24

    sheet = Image.new("RGB", (total_w, total_h), (28, 20, 18))
    draw = ImageDraw.Draw(sheet)

    tile = 12
    for y in range(0, total_h, tile):
        for x in range(0, total_w, tile):
            if ((x // tile) + (y // tile)) % 2 == 1:
                draw.rectangle([x, y, x + tile - 1, y + tile - 1], fill=(44, 32, 28))

    for i, (name, img) in enumerate(bg_imgs):
        thumb = img.resize((130, 224), Image.Resampling.LANCZOS)
        x0 = 40 + i * 200
        sheet.paste(thumb, (x0, 12))
        draw.text((x0, 240), name, fill=(248, 250, 252))

    y_offset = 268
    for i, (name, img) in enumerate(spr_imgs):
        r, c = divmod(i, cols)
        x0 = c * cell_w
        y0 = y_offset + r * cell_h
        scale = min((cell_w - 22) / max(1, img.width), (cell_h - 32) / max(1, img.height))
        preview = img.resize((max(1, int(img.width * scale)), max(1, int(img.height * scale))), Image.Resampling.NEAREST)
        px = x0 + (cell_w - preview.width) // 2
        py = y0 + (cell_h - 22 - preview.height) // 2
        sheet.paste(preview, (px, py), preview)
        draw.text((x0 + 8, y0 + cell_h - 18), name, fill=(248, 250, 252))

    sheet.save(CONTACT_PATH)
    print(f"Saved contact sheet: {CONTACT_PATH}")


def build_store_assets(bg_day: Image.Image, spr_map: dict[str, Image.Image]) -> None:
    os.makedirs(STORE_DIR, exist_ok=True)
    # 512x512 Play Store icon
    icon = Image.new("RGBA", (512, 512), (11, 19, 36, 255))
    d = ImageDraw.Draw(icon)
    d.ellipse([36, 36, 476, 476], fill=(19, 35, 62, 255), outline=(34, 211, 238, 255), width=8)
    d.ellipse([66, 66, 446, 446], fill=(26, 47, 79, 255))

    stack = [
        ("prop_plate", 365, 340),
        ("ing_bun_bottom", 322, 300),
        ("ing_patty", 274, 310),
        ("ing_cheddar", 232, 310),
        ("ing_lettuce", 196, 320),
        ("ing_bun_top", 122, 305),
    ]
    for key, cy, max_w in stack:
        im = spr_map[key]
        sc = max_w / max(1, im.width)
        pw, ph = max(1, int(im.width * sc)), max(1, int(im.height * sc))
        resized = im.resize((pw, ph), Image.Resampling.LANCZOS)
        icon.paste(resized, ((512 - pw) // 2, cy - ph // 2), resized)

    icon.convert("RGB").save(os.path.join(STORE_DIR, "icon_512.png"), optimize=True)

    # 1024x500 Feature Graphic
    fg = Image.new("RGBA", (1024, 500), (11, 16, 32, 255))
    bg_crop = bg_day.resize((1024, 1820), Image.Resampling.LANCZOS).crop((0, 620, 1024, 1120)).convert("RGBA")
    fg.paste(bg_crop, (0, 0))
    overlay = Image.new("RGBA", (1024, 500), (7, 11, 22, 130))
    fg = Image.alpha_composite(fg, overlay)

    # Paste Chef Benny on left, burger stack on center-right, villains on right
    def place(key: str, cx: int, bottom_y: int, target_h: int) -> None:
        im = spr_map[key]
        sc = target_h / max(1, im.height)
        pw, ph = max(1, int(im.width * sc)), max(1, int(im.height * sc))
        r = im.resize((pw, ph), Image.Resampling.LANCZOS)
        fg.paste(r, (cx - pw // 2, bottom_y - ph), r)

    place("chef_puff", 180, 458, 250)
    place("enemy_pretzel_1", 830, 456, 175)
    place("enemy_chili_1", 928, 458, 165)

    # Center-right stacked showcase burger
    fstack = [
        ("prop_plate", 460, 260),
        ("ing_bun_bottom", 425, 225),
        ("ing_patty", 386, 232),
        ("ing_cheddar", 352, 232),
        ("ing_lettuce", 322, 240),
        ("ing_bun_top", 268, 228),
    ]
    for key, cy, max_w in fstack:
        im = spr_map[key]
        sc = max_w / max(1, im.width)
        pw, ph = max(1, int(im.width * sc)), max(1, int(im.height * sc))
        r = im.resize((pw, ph), Image.Resampling.LANCZOS)
        fg.paste(r, (512 - pw // 2, cy - ph // 2), r)

    gd = ImageDraw.Draw(fg)
    try:
        font_lg = ImageFont.truetype("/System/Library/Fonts/Supplemental/Impact.ttf", 78)
        font_sm = ImageFont.truetype("/System/Library/Fonts/Supplemental/Arial Bold.ttf", 24)
    except Exception:
        font_lg = ImageFont.load_default()
        font_sm = ImageFont.load_default()

    gd.text((512, 74), "SIZZLE STACK", anchor="mm", font=font_lg, fill=(248, 250, 252), stroke_width=5, stroke_fill=(11, 16, 32))
    gd.text((512, 134), "16-BIT ARCADE DINER PLATFORMER", anchor="mm", font=font_sm, fill=(34, 211, 238))
    fg.convert("RGB").save(os.path.join(STORE_DIR, "feature_graphic_1024x500.png"), optimize=True)
    print(f"Saved store assets to {STORE_DIR}")


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    bg_imgs = [(name, process_backdrop(name)) for name in BACKDROPS]
    spr_imgs = [(name, process_sprite(name, th)) for name, th in SPRITES.items()]
    build_contact_sheet(bg_imgs, spr_imgs)
    build_store_assets(bg_imgs[0][1], dict(spr_imgs))
    print(f"Processed {len(bg_imgs)} backdrops and {len(spr_imgs)} sprites into {OUT_DIR}")


if __name__ == "__main__":
    main()
