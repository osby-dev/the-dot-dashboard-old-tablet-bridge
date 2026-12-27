#!/usr/bin/env python3
"""Genera los fondos JPG genéricos del dashboard (1280x800).

Los JPG son binarios: si el repo se sube con una herramienta que
solo acepta texto UTF-8, este script los recrea en local.
Requiere Pillow (`pip install pillow`). Sin fotos de nadie:
degradado oscuro, grano, luna de puntos y silueta abstracta.
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "res", "drawable-nodpi")
W, H = 1280, 800


def base(top=(8, 8, 12), bottom=(26, 24, 30)):
    img = Image.new("RGB", (W, H), top)
    px = img.load()
    for y in range(H):
        t = y / H
        row = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        for x in range(0, W, 4):
            for dx in range(4):
                px[x + dx, y] = row
    return img


def grain(img, amount=14, seed=7):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(H):
        for x in range(W):
            n = rnd.randint(-amount, amount)
            r, g, b = px[x, y]
            px[x, y] = (max(0, min(255, r + n)),
                        max(0, min(255, g + n)),
                        max(0, min(255, b + n)))
    return img


def dot_moon(draw, cx, cy, radius, color=(255, 30, 30)):
    step = 16
    for yy in range(cy - radius, cy + radius, step):
        for xx in range(cx - radius, cx + radius, step):
            if (xx - cx) ** 2 + (yy - cy) ** 2 <= radius ** 2:
                draw.ellipse([xx - 3, yy - 3, xx + 3, yy + 3], fill=color)


def hills(draw):
    pts = [(0, H)]
    for x in range(0, W + 80, 80):
        pts.append((x, int(H * 0.78 + 46 * math.sin(x / 210.0))))
    pts.append((W, H))
    draw.polygon(pts, fill=(12, 12, 14))


def make(name, moon=True, blur=False, seed=7):
    img = base()
    draw = ImageDraw.Draw(img)
    if moon:
        dot_moon(draw, int(W * 0.80), int(H * 0.30), 120)
    hills(draw)
    img = grain(img, seed=seed)
    if blur:
        img = img.filter(ImageFilter.GaussianBlur(18))
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name)
    img.save(path, "JPEG", quality=86)
    print(path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    make("fondo.jpg", seed=7)
    make("fondo_blur.jpg", blur=True, seed=7)
    make("ambiente.jpg", seed=11)
