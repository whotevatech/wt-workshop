"""Procedural pixel art for WT Workshop 0.9 bows, crossbows, arrows and their parts.

Run from the project root:  python3 tools/build-ranged-art.py
Writes 32x32 grayscale (tintable) layers plus untinted arrow/firework overlays into
src/main/resources/assets/wt_workshop/textures/item. Needs Pillow.
"""
import math
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/wt_workshop/textures/item"
N = 32
R2 = math.sqrt(0.5)
D = (R2, R2)      # along the bowstring: top-left -> bottom-right
NV = (R2, -R2)    # bulge / shooting direction: bottom-left -> top-right


def blank():
    return Image.new("RGBA", (N, N), (0, 0, 0, 0))


def shade(mask, light=208, hi=238, lo=128, outline=58, add_outline=True):
    """Turn a set of (x, y) pixels into a shaded grayscale sprite lit from the top-left."""
    img = blank()
    px = img.load()
    inside = set(mask)
    for (x, y) in inside:
        v = light
        if (x - 1, y) not in inside or (x, y - 1) not in inside:
            v = hi
        if (x + 1, y) not in inside or (x, y + 1) not in inside:
            v = lo if v != hi else (hi + lo) // 2
        px[x, y] = (v, v, v, 255)
    if add_outline:
        for (x, y) in inside:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in inside and 0 <= q[0] < N and 0 <= q[1] < N and px[q][3] == 0:
                    px[q] = (outline, outline, outline, 255)
    return img


def curve_mask(points_fn, u0, u1, thick_fn, steps=400):
    """Pixels within thick(u)/2 of a parametric curve."""
    samples = [(u0 + (u1 - u0) * i / steps) for i in range(steps + 1)]
    pts = [(points_fn(u), thick_fn(u), u) for u in samples]
    out = {}
    for y in range(N):
        for x in range(N):
            cx, cy = x + 0.5, y + 0.5
            best = None
            for (p, t, u) in pts:
                d = math.hypot(cx - p[0], cy - p[1])
                if d <= t / 2 and (best is None or d < best[0]):
                    best = (d, u)
            if best:
                out[(x, y)] = best[1]
    return out


def line(img, a, b, color, width=1):
    px = img.load()
    steps = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 3) + 1
    for i in range(steps + 1):
        t = i / steps
        x, y = a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t
        for ox in range(width):
            for oy in range(width):
                xi, yi = int(x + ox - (width - 1) / 2), int(y + oy - (width - 1) / 2)
                if 0 <= xi < N and 0 <= yi < N:
                    c = color(i) if callable(color) else color
                    px[xi, yi] = c


def add(p, v, s):
    return (p[0] + v[0] * s, p[1] + v[1] * s)


# ---------------- bow ----------------
BOW_C = (14.5, 17.5)
BOW_STATES = [  # (half length, bulge, tip offset, string pull)
    (14.0, 7.0, 0.0, 0.0),
    (13.5, 7.4, -0.6, -3.0),
    (13.0, 7.8, -1.2, -5.5),
    (12.4, 8.2, -1.8, -8.0),
]


def bow_point(state, u):
    L, B, vt, _ = state
    v = vt + (B - vt) * (1 - (u / L) ** 2)
    return add(add(BOW_C, D, u), NV, v)


def bow_layers(state):
    L, B, vt, s = state
    grip_half = 3.4
    pts = curve_mask(lambda u: bow_point(state, u), -L, L, lambda u: 4.1 - 1.9 * (abs(u) / L) ** 1.3)
    limbs = [p for p, u in pts.items() if abs(u) > grip_half]
    grip_pts = curve_mask(lambda u: add(bow_point(state, u), NV, -0.6), -grip_half - 0.6, grip_half + 0.6, lambda u: 4.6)
    grip = list(grip_pts.keys())
    limb_img = shade(limbs)
    grip_img = shade(grip, light=196, hi=226, lo=112)
    # grip wrap lines
    gp = grip_img.load()
    for k in (-2, 0, 2):
        c = add(bow_point(state, k), NV, -0.6)
        for t in (-2, -1, 0, 1, 2):
            q = add(c, NV, t * 0.8)
            x, y = int(q[0]), int(q[1])
            if 0 <= x < N and 0 <= y < N and gp[x, y][3] and gp[x, y][0] > 90:
                gp[x, y] = (150, 150, 150, 255)
    tip_a, tip_b = bow_point(state, -L), bow_point(state, L)
    mid = add(BOW_C, NV, s + vt * 0.3)
    string = blank()
    line(string, tip_a, mid, lambda i: (232, 232, 232, 255) if i % 4 else (200, 200, 200, 255))
    line(string, mid, tip_b, lambda i: (232, 232, 232, 255) if i % 4 else (200, 200, 200, 255))
    return grip_img, limb_img, string, mid


def arrow_overlay(nock, direction, length, img=None):
    img = img or blank()
    tip = add(nock, direction, length)
    shaft_end = add(nock, direction, length - 3.2)
    line(img, nock, shaft_end, (126, 92, 58, 255))
    line(img, add(nock, (0.35, 0.35), 1), add(shaft_end, (0.35, 0.35), 1), (92, 66, 40, 255))
    # head
    px = img.load()
    perp = (direction[1], -direction[0])
    for i in range(5):
        c = add(shaft_end, direction, i * 0.8)
        w = (4 - i) * 0.5
        for t in [x * 0.5 for x in range(-int(w * 2), int(w * 2) + 1)]:
            q = add(c, perp, t)
            x, y = int(q[0]), int(q[1])
            if 0 <= x < N and 0 <= y < N:
                v = 218 if t <= 0 else 160
                px[x, y] = (v, v, v + 6, 255)
    # fletching
    for i in range(4):
        base = add(nock, direction, 0.6 + i * 0.9)
        for side in (-1, 1):
            for t in (1, 2):
                if t == 2 and i in (0, 3):
                    continue
                q = add(base, perp, side * t * 0.9)
                x, y = int(q[0]), int(q[1])
                if 0 <= x < N and 0 <= y < N:
                    px[x, y] = (236, 236, 230, 255) if side < 0 else (198, 198, 190, 255)
    return img


def save(img, name):
    img.save(OUT / (name + ".png"))


def build_bow():
    for i, st in enumerate(BOW_STATES):
        grip, limbs, string, mid = bow_layers(st)
        suffix = "" if i == 0 else f"_pulling_{i - 1}"
        if i == 0:
            save(grip, "bow_handle")
        save(limbs, "bow_head" + suffix)
        save(string, "bow_binding" + suffix)
        if i > 0:
            save(arrow_overlay(mid, NV, 15.5 + (i - 1) * 2.2), "bow_arrow" + suffix)


# ---------------- crossbow ----------------
CB_BUTT = (4.5, 27.5)
CB_FRONT = (24.0, 8.0)
CB_F = (21.0, 11.0)  # prod centre
CB_STRING = [-1.8, -4.5, -7.5, -10.5]  # standby, pulling 0..2 (and charged = last)


def build_crossbow():
    stock = set(curve_mask(lambda u: (CB_BUTT[0] + (CB_FRONT[0] - CB_BUTT[0]) * u, CB_BUTT[1] + (CB_FRONT[1] - CB_BUTT[1]) * u), 0, 1, lambda u: 4.2 if u < 0.62 else 3.2).keys())
    # pistol grip
    gc = add(add(CB_BUTT, NV, 7.5), D, 2.8)
    stock |= set(curve_mask(lambda u: add(gc, D, u), -1.2, 2.4, lambda u: 3.0).keys())
    stock_img = shade(list(stock), light=196, hi=226, lo=110)
    sp = stock_img.load()
    for t in range(6, 20):
        q = add(add(CB_BUTT, NV, t), D, -0.9)
        x, y = int(q[0]), int(q[1])
        if sp[x, y][3] and sp[x, y][0] > 90:
            sp[x, y] = (150, 150, 150, 255)
    save(stock_img, "crossbow_handle")
    L = 11.0

    def prod_point(u, bend):
        return add(add(CB_F, D, u), NV, -(0.045 + bend) * u * u)

    states = [0.0, 0.004, 0.008, 0.012]
    names = ["", "_pulling_0", "_pulling_1", "_pulling_2"]
    for bend, s, name in zip(states, CB_STRING, names):
        prod = curve_mask(lambda u: prod_point(u, bend), -L, L, lambda u: 3.0 - 1.4 * abs(u) / L)
        save(shade(list(prod.keys())), "crossbow_head" + name)
        string = blank()
        mid = add(CB_F, NV, s)
        line(string, prod_point(-L, bend), mid, (232, 232, 232, 255))
        line(string, mid, prod_point(L, bend), (232, 232, 232, 255))
        save(string, "crossbow_binding" + name)
    # charged: string held at the catch, prod fully bent
    bend = states[-1]
    string = blank()
    mid = add(CB_F, NV, CB_STRING[-1])
    line(string, prod_point(-L, bend), mid, (232, 232, 232, 255))
    line(string, mid, prod_point(L, bend), (232, 232, 232, 255))
    save(string, "crossbow_binding_charged")
    save(shade(list(curve_mask(lambda u: prod_point(u, bend), -L, L, lambda u: 3.0 - 1.4 * abs(u) / L).keys())), "crossbow_head_charged")
    save(arrow_overlay(mid, NV, 17.0), "crossbow_arrow")
    # firework rocket along the stock
    fw = blank()
    p = fw.load()
    a, b = add(mid, NV, 1.0), add(mid, NV, 12.0)
    for w, col in ((3, (190, 40, 40, 255)),):
        line(fw, a, b, col, width=w)
    for k in range(2, 11, 3):
        q = add(mid, NV, k)
        line(fw, add(q, D, -1.2), add(q, D, 1.2), (236, 236, 236, 255))
    tip = add(b, NV, 1.6)
    line(fw, b, tip, (80, 80, 80, 255), width=2)
    save(fw, "crossbow_firework")


# ---------------- arrows ----------------
def build_arrow_item():
    nock = (5.0, 27.0)
    tip = (27.0, 5.0)
    shaft_end = add(tip, NV, -5.5)
    shaft = blank()
    line(shaft, nock, shaft_end, (214, 214, 214, 255), width=1)
    line(shaft, add(nock, (1, 0), 1), add(shaft_end, (1, 0), 1), (150, 150, 150, 255), width=1)
    save(shaft, "arrow_shaft")
    head = set()
    perp = (NV[1], -NV[0])
    for i in range(14):
        c = add(shaft_end, NV, i * 0.45)
        w = 2.6 * (1 - i / 14)
        for t in [x * 0.25 for x in range(-int(w * 4), int(w * 4) + 1)]:
            q = add(c, perp, t)
            head.add((int(q[0]), int(q[1])))
    save(shade(list(head)), "arrow_head")
    fl = set()
    for i in range(14):
        base = add(nock, NV, 0.8 + i * 0.5)
        w = 1.0 + 1.6 * min(1.0, i / 8.0)
        for side in (-1, 1):
            for t in [x * 0.3 for x in range(2, int(w / 0.3) + 2)]:
                q = add(base, perp, side * t)
                fl.add((int(q[0]), int(q[1])))
    save(shade(list(fl), light=220, hi=244, lo=150), "arrow_fletching")


# ---------------- parts ----------------
def build_parts():
    # bow limb: one curved limb, thick at the grip end and tapering to the tip
    pts = curve_mask(lambda u: add((7.0 + 20.0 * u, 27.0 - 22.0 * u), D, -6.5 * math.sin(math.pi * u)), 0, 1, lambda u: 4.2 - 2.4 * u)
    save(shade(list(pts.keys())), "part_bow_limb")
    # bowstring: loops at both ends joined by a gently curved string
    s = set()
    a, b = (7.0, 25.0), (25.0, 7.0)
    for i in range(61):
        t = i / 60
        q = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
        q = add(q, D, 2.2 * math.sin(math.pi * t))
        s.add((int(q[0]), int(q[1])))
    for c in (a, b):
        for k in range(24):
            ang = 2 * math.pi * k / 24
            s.add((int(c[0] + 2.2 * math.cos(ang)), int(c[1] + 2.2 * math.sin(ang))))
    save(shade(list(s), light=226, hi=244, lo=170, outline=90), "part_bowstring")
    # arrow head: a broad triangular point with a short socket
    head = set()
    perp = (NV[1], -NV[0])
    tip, base = (25.5, 6.5), (13.0, 19.0)
    length = math.dist(tip, base)
    for i in range(int(length / 0.3) + 1):
        c = add(base, NV, i * 0.3)
        w = 6.0 * (1 - i * 0.3 / length)
        for t in [x * 0.25 for x in range(-int(w * 4), int(w * 4) + 1)]:
            q = add(c, perp, t)
            head.add((int(q[0]), int(q[1])))
    for i in range(14):
        c = add(base, NV, -i * 0.4)
        for t in (-1.0, -0.5, 0.0, 0.5, 1.0):
            q = add(c, perp, t)
            head.add((int(q[0]), int(q[1])))
    save(shade(list(head)), "part_arrow_head")
    # arrow shaft with nock
    sh = set(curve_mask(lambda u: (5.5 + 21 * u, 26.5 - 21 * u), 0, 1, lambda u: 2.0).keys())
    sh -= {(5, 26), (6, 26)}
    save(shade(list(sh), light=200, hi=228, lo=122), "part_arrow_shaft")
    # fletching: a feather
    fe = set()
    for i in range(40):
        c = add((8.0, 24.0), NV, i * 0.5)
        w = 4.2 * math.sin(math.pi * min(1, i / 36)) if i < 37 else 0
        for t in [x * 0.3 for x in range(-int(w / 0.3), int(w / 0.3) + 1)]:
            fe.add((int(add(c, perp, t)[0]), int(add(c, perp, t)[1])))
    img = shade(list(fe), light=222, hi=244, lo=150)
    line(img, (8, 24), (24, 8), (120, 120, 120, 255))
    save(img, "part_fletching")


def build_patterns_and_casts():
    blank_pattern = Image.open(OUT / "blank_pattern.png").convert("RGBA")
    for part in ("bow_limb", "bowstring", "arrow_head", "arrow_shaft", "fletching"):
        sprite = Image.open(OUT / f"part_{part}.png").convert("RGBA")
        bbox = sprite.getbbox()
        crop = sprite.crop(bbox)
        scale = 19 / max(crop.size)
        crop = crop.resize((max(1, round(crop.size[0] * scale)), max(1, round(crop.size[1] * scale))), Image.NEAREST)
        ox, oy = (N - crop.size[0]) // 2, (N - crop.size[1]) // 2
        for cast in (False, True):
            base = blank_pattern.copy()
            bp = base.load()
            if cast:
                for y in range(N):
                    for x in range(N):
                        r, g, b, a = bp[x, y]
                        if a:
                            v = (r + g + b) / 3
                            bp[x, y] = (min(255, int(v * 1.65)), min(210, int(v * 1.16)), min(82, int(v * 0.35)), a)
            cp = crop.load()
            for y in range(crop.size[1]):
                for x in range(crop.size[0]):
                    if cp[x, y][3]:
                        lit = cp[x, y][0] > 200
                        if cast:
                            bp[ox + x, oy + y] = (150, 96, 8, 255) if lit else (118, 72, 4, 255)
                        else:
                            bp[ox + x, oy + y] = (90, 52, 26, 255) if lit else (66, 36, 16, 255)
            save(base, f"{part}_{'cast' if cast else 'pattern'}")


if __name__ == "__main__":
    build_bow()
    build_crossbow()
    build_arrow_item()
    build_parts()
    build_patterns_and_casts()
    print("ranged art written to", OUT)
