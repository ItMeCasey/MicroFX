"""The logo: a voxel enchanted book with floating letters on the studio's night tile. Run: python branding/source/make_icon.py"""
import base64
import io
import math
import random
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[1] / "icon"
LIGHT = (-0.35, 0.75, 0.56)
FACES = {  # normal: corners
    (1, 0, 0): ((1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)), (-1, 0, 0): ((0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)),
    (0, 1, 0): ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)), (0, -1, 0): ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)),
    (0, 0, 1): ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)), (0, 0, -1): ((0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)),
}


def view(p, yaw, pitch):
    x, y, z = p
    c, s = math.cos(yaw), math.sin(yaw)
    x, z = c * x + s * z, -s * x + c * z
    c, s = math.cos(pitch), math.sin(pitch)
    y, z = c * y - s * z, s * y + c * z
    return x, y, z


def jitter(color, amount=0.09):
    f = 1 + random.uniform(-amount, amount)
    return tuple(min(255, int(v * f)) for v in color)


def render(voxels, motes, yaw, pitch, size=1024):
    """voxels: {(x,y,z): color}; motes: [(x,y,z,edge,color)], free cubes that glow."""
    yaw, pitch = math.radians(yaw), math.radians(pitch)
    polys = []

    def cube(at, edge, color, hidden, glow):
        for normal, corners in FACES.items():
            n = view(normal, yaw, pitch)
            if n[2] <= 1e-6 or hidden(normal):
                continue
            points = [view([at[k] + edge * c[k] for k in range(3)], yaw, pitch) for c in corners]
            shade = (0.9 + 0.2 * n[1]) if glow else 0.6 + 0.5 * max(0.0, sum(n[k] * LIGHT[k] for k in range(3)))
            polys.append((sum(p[2] for p in points) / 4, [(p[0], -p[1]) for p in points],
                          tuple(min(255, int(v * shade)) for v in color), glow))

    for (x, y, z), color in voxels.items():
        cube((x, y, z), 1, color, lambda n: (x + n[0], y + n[1], z + n[2]) in voxels, False)
    for x, y, z, edge, color in motes:
        cube((x - edge / 2, y - edge / 2, z - edge / 2), edge, color, lambda n: False, True)
    xs = [p[0] for q in polys for p in q[1]]
    ys = [p[1] for q in polys for p in q[1]]
    big = size * 2
    scale = big * 0.86 / max(max(xs) - min(xs), max(ys) - min(ys))
    ox, oy = big / 2 - scale * (max(xs) + min(xs)) / 2, big / 2 - scale * (max(ys) + min(ys)) / 2
    art, halo = Image.new("RGBA", (big, big)), Image.new("RGBA", (big, big))
    draw, glow_draw = ImageDraw.Draw(art), ImageDraw.Draw(halo)
    for _, points, color, glow in sorted(polys, key=lambda q: q[0]):
        shape = [(ox + scale * x, oy + scale * y) for x, y in points]
        draw.polygon(shape, fill=color + (255,))
        if glow:
            glow_draw.polygon(shape, fill=color + (200,))
    return art.resize((size, size), Image.LANCZOS), halo.resize((size, size), Image.LANCZOS)


def tile():
    n = 32
    small = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            cx, cy = min(max(x, 3.5), n - 4.5), min(max(y, 3.5), n - 4.5)
            if math.hypot(x - cx, y - cy) > 4:
                continue
            g = max(0.0, 1.0 - math.hypot(x - 20, y - 11) / 18)
            small.putpixel((x, y), tuple(int(a + (b - a) * g) for a, b in zip((24, 22, 38), (34, 74, 104))) + (255,))
    edge = small.copy()
    for y in range(n):
        for x in range(n):
            if small.getpixel((x, y))[3] and any(not (0 <= x + dx < n and 0 <= y + dy < n) or not small.getpixel((x + dx, y + dy))[3]
                                                 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                edge.putpixel((x, y), (58, 54, 88, 255) if y < n // 2 else (46, 42, 70, 255))
    return edge.resize((1024, 1024), Image.NEAREST)


def compose(art, halo):
    icon = tile()
    alpha = icon.getchannel("A")
    rim = art.getchannel("A").point(lambda a: 255 if a > 128 else 0).filter(ImageFilter.MaxFilter(17))
    icon.paste(Image.new("RGBA", icon.size, (8, 7, 14, 255)), (0, 0), ImageChops.multiply(rim, alpha))
    icon.alpha_composite(halo.filter(ImageFilter.GaussianBlur(22)))
    icon.alpha_composite(art)
    icon.putalpha(ImageChops.multiply(icon.getchannel("A"), alpha))
    return icon


def book():
    v = {}
    for x in range(12):
        for z in range(9):
            for y in range(4):
                if y in (0, 3) or x == 0:
                    v[x, y, z] = jitter((112, 44, 132))
                elif x < 11 and 0 < z < 8:
                    v[x, y, z] = jitter((232, 222, 196), 0.06)
    for x in range(3, 9):
        for z in (2, 6):
            v[x, 3, z] = jitter((255, 200, 70))
    for z in range(2, 7):
        v[3, 3, z] = v[8, 3, z] = jitter((255, 200, 70))
    v[5, 3, 4] = v[6, 3, 4] = (90, 240, 255)
    glyphs = (["##.", ".#.", ".##"], ["#.#", "###", "..#"], ["###", "#..", "##."], ["#..", "###", "#.#"], [".#.", "##.", ".##"])
    motes = []
    for i, (gx, gy, gz) in enumerate(((-2, 8, 7), (2, 11, 1), (7, 8, 9), (10, 12, 3), (13, 7, 6))):
        for row, line in enumerate(glyphs[i]):
            for col, mark in enumerate(line):
                if mark == "#":
                    motes.append((gx + col * 0.62, gy - row * 0.62, gz, 0.6, (214, 176, 255)))
    for _ in range(22):
        motes.append((random.uniform(-2, 14), random.uniform(5, 13), random.uniform(-1, 10), 0.25 + random.random() * 0.4,
                      random.choice(((255, 85, 255), (120, 240, 255), (255, 235, 140)))))
    return v, motes, 32, 30


OUT.mkdir(parents=True, exist_ok=True)
random.seed(10)
voxels, motes, yaw, pitch = book()
icon = compose(*render(voxels, motes, yaw, pitch))
for size in (32, 64, 128, 256, 512, 1024):
    icon.resize((size, size), Image.LANCZOS).save(OUT / f"icon_{size}.png", optimize=True)
buffer = io.BytesIO()
icon.resize((512, 512), Image.LANCZOS).save(buffer, "PNG")
(OUT / "icon.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512"><image width="512" height="512" '
                              f'href="data:image/png;base64,{base64.b64encode(buffer.getvalue()).decode()}"/></svg>\n', encoding="utf-8")
icon.resize((128, 128), Image.LANCZOS).save(Path(__file__).resolve().parents[2] / "common/src/main/resources/icon.png", optimize=True)
