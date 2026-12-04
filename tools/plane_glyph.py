#!/usr/bin/env python3
"""Знак Margy Gram с 2026-11-13: скруглённый бумажный самолётик носом вперёд.

Форма взята из Material Symbols Rounded «navigation» (Google, Apache 2.0):
наконечник со скруглёнными углами и изломом посередине снизу. Самолётик стоит
ровно по центру поля, без прежнего подъёма. Левая половина белая, правая чуть
голубее: сгиб бумаги без отдельного ребра, как было у старого знака.

Отсюда же берутся все его копии: иконка приложения (векторный слой и png для
старых лаунчеров), значок у имени и плоскости 3D-модели на экране Margy Gram.

  python3 plane_glyph.py <корень дерева сборки telegram>
"""
import math
import os
import re
import subprocess
import sys
import tempfile

from PIL import Image

PATH = ("M480-252 207-128q-9.75 5-18.37 2.5Q180-128 174-133.89q-6-5.88-8.5-14.71-2.5-8.83 2.5-18.4"
        "l285-650q3.65-9 11.3-13.5 7.66-4.5 15.68-4.5t15.69 4.5Q503.35-826 507-817l285 650q5 9.57 2.5 18.4"
        "-2.5 8.83-8.5 14.71-6 5.89-14.62 8.39-8.63 2.5-18.38-2.5L480-252Z")
# во сколько раз шире исходного глифа: «navigation» узковат для знака
WIDE = 1.3
LEFT = "#FFFFFF"
RIGHT = "#E8EEF8"
GREEN = (141, 209, 176)
PALETTE = {
    "default": GREEN, "night": (29, 43, 36), "lavender": (183, 168, 224),
    "sand": (231, 200, 140), "sea": (127, 196, 214), "rose": (224, 154, 154),
}


def points(step=6):
    """Контур глифа точками (кривые разбиты), в координатах поля 0..960, y вниз от -960."""
    tokens = re.findall(r"[MLlQqTtZz]|-?\d*\.?\d+", PATH)
    pts, i, cmd = [], 0, None
    x = y = 0.0
    cx = cy = None  # контрольная точка прошлой кривой
    def num():
        nonlocal i
        v = float(tokens[i]); i += 1
        return v
    while i < len(tokens):
        t = tokens[i]
        if re.match(r"[A-Za-z]", t):
            cmd = t; i += 1
            if cmd in "Zz":
                continue
        if cmd == "M":
            x, y = num(), num(); pts.append((x, y)); cmd = "L"; cx = None
        elif cmd == "L":
            x, y = num(), num(); pts.append((x, y)); cx = None
        elif cmd == "l":
            x += num(); y += num(); pts.append((x, y)); cx = None
        elif cmd in "Qq":
            a, b, c, d = num(), num(), num(), num()
            if cmd == "q":
                a, b, c, d = x + a, y + b, x + c, y + d
            for k in range(1, step + 1):
                s = k / step
                px = (1 - s) ** 2 * x + 2 * (1 - s) * s * a + s * s * c
                py = (1 - s) ** 2 * y + 2 * (1 - s) * s * b + s * s * d
                pts.append((px, py))
            cx, cy = a, b
            x, y = c, d
        elif cmd in "Tt":
            c, d = num(), num()
            if cmd == "t":
                c, d = x + c, y + d
            a, b = (2 * x - cx, 2 * y - cy) if cx is not None else (x, y)
            for k in range(1, step + 1):
                s = k / step
                pts.append(((1 - s) ** 2 * x + 2 * (1 - s) * s * a + s * s * c,
                            (1 - s) ** 2 * y + 2 * (1 - s) * s * b + s * s * d))
            cx, cy = a, b
            x, y = c, d
        else:
            raise ValueError(t)
    return pts


def bounds():
    p = points()
    xs = [a for a, _ in p]; ys = [b for _, b in p]
    return min(xs), min(ys), max(xs), max(ys)


X0, Y0, X1, Y1 = bounds()
CX, CY = (X0 + X1) / 2, (Y0 + Y1) / 2
H = Y1 - Y0


def halves():
    """Левая и правая половины контура, разрезанные по вертикали через нос."""
    p = points()
    apex = min(range(len(p)), key=lambda k: p[k][1])
    left = [(CX, p[0][1])] + p[:apex + 1]
    left[-1] = (CX, left[-1][1])
    right = [(CX, p[apex][1])] + p[apex + 1:]
    right[-1] = (CX, p[0][1])
    return left, right


def svg(size, height_frac):
    s = size * height_frac / H
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {size} {size}">
<defs><clipPath id="l"><rect x="0" y="-960" width="{CX}" height="960"/></clipPath>
<clipPath id="r"><rect x="{CX}" y="-960" width="960" height="960"/></clipPath></defs>
<g transform="translate({size/2},{size/2}) scale({s * WIDE},{s}) translate({-CX},{-CY})">
<path d="{PATH}" fill="{LEFT}" clip-path="url(#l)"/><path d="{PATH}" fill="{RIGHT}" clip-path="url(#r)"/></g></svg>'''


def glyph(size, height_frac):
    with tempfile.TemporaryDirectory() as d:
        f = os.path.join(d, "g.svg"); o = os.path.join(d, "g.png")
        open(f, "w").write(svg(size, height_frac))
        subprocess.run(["rsvg-convert", "-o", o, f], check=True)
        return Image.open(o).convert("RGBA")


def draw(size, color=GREEN, shape="rounded", height_frac=0.46):
    big = 512
    im = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    mask = Image.new("L", (big, big), 0)
    from PIL import ImageDraw
    m = ImageDraw.Draw(mask)
    if shape == "round":
        m.ellipse([0, 0, big - 1, big - 1], fill=255)
    else:
        m.rounded_rectangle([0, 0, big - 1, big - 1], int(big * 0.22), fill=255)
    im.paste(Image.new("RGB", (big, big), color), (0, 0), mask)
    im.alpha_composite(glyph(big, height_frac))
    return im.resize((size, size), Image.LANCZOS)


def vector(viewport, height, background=None, radius=0):
    """VectorDrawable: глиф высотой height в поле viewport, по центру."""
    s = height / H
    tx, ty = viewport / 2 - s * WIDE * CX, viewport / 2 - s * CY
    bg = ""
    if background:
        v, r = viewport, radius
        bg = (f'    <path android:fillColor="{background}" android:pathData="M{r},0 L{v-r},0 A{r},{r} 0 0 1 {v},{r} '
              f'L{v},{v-r} A{r},{r} 0 0 1 {v-r},{v} L{r},{v} A{r},{r} 0 0 1 0,{v-r} L0,{r} A{r},{r} 0 0 1 {r},0 Z" />\n')
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Знак Margy Gram: скруглённый самолётик (Material Symbols Rounded «navigation», Apache 2.0), tools/plane_glyph.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{viewport}dp"
    android:height="{viewport}dp"
    android:viewportWidth="{viewport}"
    android:viewportHeight="{viewport}">
{bg}    <group android:scaleX="{s * WIDE:.6f}" android:scaleY="{s:.6f}" android:translateX="{tx:.4f}" android:translateY="{ty:.4f}">
        <group>
            <clip-path android:pathData="M0,-960 L{CX:.2f},-960 L{CX:.2f},0 L0,0 Z" />
            <path android:fillColor="{LEFT}" android:pathData="{PATH}" />
        </group>
        <group>
            <clip-path android:pathData="M{CX:.2f},-960 L960,-960 L960,0 L{CX:.2f},0 Z" />
            <path android:fillColor="{RIGHT}" android:pathData="{PATH}" />
        </group>
    </group>
</vector>
'''


def java_polys(height=1.0):
    """Половины для 3D-модели: x вправо, y вверх, высота height, центр в нуле."""
    c = height / H
    out = []
    for half in halves():
        pts = [((x - CX) * c * WIDE, -(y - CY) * c) for x, y in half]
        out.append(", ".join("%.4ff, %.4ff" % p for p in pts))
    return out


def main(root):
    res = os.path.join(root, "TMessagesProj/src/main/res")
    res_sa = os.path.join(root, "TMessagesProj_AppStandalone/src/main/res")
    # монохромный слой и белый слой адаптивной иконки: глиф 46dp в поле 108
    open(f"{res}/drawable/margelet_plane.xml", "w").write(vector(108, 42))
    # значок у имени: поле 24, глиф 14
    open(f"{res}/drawable/margelet_badge_plane.xml", "w").write(vector(24, 13))
    for name, color in (("margelet_badge", "#8DD1B0"), ("margelet_badge_lavender", "#B7A8E0"), ("margelet_badge_yellow", "#EBC85C")):
        p = f"{res}/drawable/{name}.xml"
        if os.path.exists(p):
            open(p, "w").write(vector(24, 13, color, 5))
    dpi = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for d, px in dpi.items():
        fg = f"{res}/mipmap-{d}/margelet_foreground.png"
        if os.path.exists(os.path.dirname(fg)):
            big = glyph(512, 42 / 108)
            big.resize((int(round(px * 108 / 48)),) * 2, Image.LANCZOS).save(fg)
        for slot, key in (("ic_launcher_sa", "default"), ("icon_2_launcher_sa", "night"), ("icon_3_launcher_sa", "lavender"),
                          ("icon_4_launcher_sa", "sand"), ("icon_5_launcher_sa", "sea"), ("icon_6_launcher_sa", "rose")):
            p = f"{res_sa}/mipmap-{d}/{slot}.png"
            if os.path.exists(p):
                draw(px, PALETTE[key]).save(p)
        for name, shape in (("ic_launcher", "rounded"), ("ic_launcher_round", "round")):
            p = f"{res}/mipmap-{d}/{name}.png"
            if os.path.exists(p):
                draw(px, GREEN, shape).save(p)
    print("left:", java_polys()[0][:80], "...")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "--java":
        for p in java_polys():
            print(p)
    elif len(sys.argv) > 1 and sys.argv[1] == "--preview":
        draw(512).save(sys.argv[2])
    else:
        main(sys.argv[1])
