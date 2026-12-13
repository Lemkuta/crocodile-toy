#!/usr/bin/env python3
"""Geometry spec of the blocky crocodile (1 voxel = 1/32 block, +Z = snout, +Y = up).

  python3 tools/model_spec.py java            # print the Java box tables for CrocodileModel.java
  python3 tools/model_spec.py preview [out]   # software render (same colours + baked shading as the mod)

Palette indices must match CrocodileModel / generate_assets.py.
"""
import math, sys
import numpy as np
from PIL import Image

GREEN, GREEN_DARK, GREEN_LIGHT, RED, RED_DARK, TONGUE, TOOTH, TOOTH_HOVER, TOOTH_PRESSED, TOOTH_DANGER, \
    EYE_WHITE, PUPIL, EYE_RED, NOSTRIL, CLAW, GRAY, SHADOW = range(17)
NAMES = ["GREEN", "GREEN_DARK", "GREEN_LIGHT", "RED", "RED_DARK", "TONGUE", "TOOTH", "TOOTH_HOVER",
         "TOOTH_PRESSED", "TOOTH_DANGER", "EYE_WHITE", "PUPIL", "EYE_RED", "NOSTRIL", "CLAW", "GRAY", "SHADOW"]
RGB = {GREEN: (46, 196, 34), GREEN_DARK: (30, 150, 36), GREEN_LIGHT: (96, 226, 62), RED: (220, 26, 30),
       RED_DARK: (150, 12, 18), TONGUE: (188, 18, 26), TOOTH: (246, 244, 236), EYE_WHITE: (252, 252, 252),
       PUPIL: (14, 14, 20), EYE_RED: (210, 24, 24), NOSTRIL: (22, 84, 30)}

# hinge of the upper jaw and pivot of the tongue (voxels)
HINGE = (0.0, 6.5, -8.0)
TONGUE_PIVOT = (0.0, 5.5, -6.5)


def sym(x0, y0, z0, x1, y1, z1, c):
    """a box and its mirror image across x = 0 (x0..x1 given for the +x side)"""
    return [(x0, y0, z0, x1, y1, z1, c), (-x1, y0, z0, -x0, y1, z1, c)]


def box(*a):
    return [tuple(a)]


def build():
    G, GL, R, RD, T = GREEN, GREEN_LIGHT, RED, RED_DARK, TONGUE
    fixed = []
    # ---- lower jaw tray: green rim with chamfered front, raised red floor
    fixed += box(-13, 0, -9, 13, 4, 14, G)
    fixed += box(-11, 0, 14, 11, 4, 16, G)
    fixed += box(-8.5, 0, 16, 8.5, 4, 17.5, G)
    fixed += box(-11.5, 4, -7.5, 11.5, 5.5, 13.5, R)
    fixed += box(-9, 4, 13.5, 9, 5.5, 14.5, R)
    fixed += box(-6.5, 4, 14.5, 6.5, 5.5, 15.5, R)
    # ---- hinge knobs (octagon) on both sides
    fixed += sym(13, 3.5, -10, 15, 9.5, -6, GL)
    fixed += sym(13, 4.5, -11, 15, 8.5, -5, GL)
    fixed += sym(15, 5.8, -8.6, 15.5, 7.2, -7.4, NOSTRIL)
    # ---- plump torso, shoulders, back spikes
    fixed += box(-10.5, 0, -17, 10.5, 10.5, -9, G)
    fixed += box(-9.5, 0, -23, 9.5, 9, -17, G)
    fixed += sym(10.5, 1.5, -15, 12.5, 7.5, -10.5, G)
    fixed += box(-1, 10.5, -13.5, 1, 12.5, -11.5, GL)
    fixed += box(-1, 10.5, -16.5, 1, 12.3, -14.7, GL)
    fixed += box(-1, 9, -20.5, 1, 10.8, -18.7, GL)
    # ---- tail: short, curls a little to the side, three spikes
    fixed += box(-6.5, 0, -29, 7.5, 7, -23, G)
    fixed += box(-4, 0, -34, 7, 5.5, -29, G)
    fixed += box(-0.5, 0, -38, 7, 4, -34, G)
    fixed += box(0, 7, -27.5, 2, 8.8, -25.5, GL)
    fixed += box(1.2, 5.5, -32.5, 3.2, 7, -30.5, GL)
    fixed += box(3.2, 4, -36.5, 5.2, 5.4, -34.5, GL)
    # ---- hind legs: chunky haunch, rounded top, flat foot with three toes
    fixed += sym(10.5, 0, -23, 16.5, 8, -15, G)
    fixed += sym(10.5, 8, -22, 15, 9.8, -16, G)
    fixed += sym(10.5, 0, -15, 17, 2.8, -10.5, G)
    for tx in (11.2, 13.2, 15.2):
        fixed += sym(tx, 0, -10.5, tx + 1.6, 1.8, -9, GL)
    # ---- front legs lying beside the tray: arm, paw, three toes
    fixed += sym(13, 0, -4.5, 17, 4.8, 1.5, G)
    fixed += sym(13, 0, 1.5, 17.5, 2.9, 5.2, G)
    for tx in (13.3, 15.1):
        fixed += sym(tx, 0, 5.2, tx + 1.6, 1.8, 6.6, GL)
    fixed += sym(16.6, 0, 5.2, 17.8, 1.8, 6.6, GL)

    upper = []
    upper += box(-11, 9.5, -7, 11, 11, 15.8, R)                # palate
    upper += box(-11, 8, -8.5, 11, 11, -7, RD)                  # throat
    upper += sym(11, 8, -8.5, 13, 11, 14, G)                    # lips
    upper += box(-11, 8, 14, 11, 11, 16, G)
    upper += box(-8.5, 8, 16, 8.5, 11, 17.5, G)
    upper += box(-13, 11, -8.5, 13, 17, 14, G)                  # shell
    upper += box(-11, 11, 14, 11, 16.5, 16, G)
    upper += box(-8.5, 11, 16, 8.5, 15.5, 17.5, G)
    upper += box(-12.5, 17, -8.5, 12.5, 25, 3, G)               # forehead / skull
    upper += box(-3, 25, -8, 3, 26.4, -4, GL)                   # little crest
    upper += sym(2.4, 17, 11.5, 4.4, 17.9, 13.3, NOSTRIL)       # nostrils
    # short chunky upper teeth along the lips: 4 per side + 5 at the front
    for z in (-0.5, 4.0, 8.5, 12.5):
        upper += sym(9.6, 5.0, z - 1.5, 12.6, 9.5, z + 1.5, TOOTH)
    for x in (-8.0, -4.0, 0.0, 4.0, 8.0):
        upper += box(x - 1.5, 5.0, 14.2, x + 1.5, 9.5, 17.2, TOOTH)

    tongue = []
    tongue += box(-7, 5.5, -7, 7, 8, 4, TONGUE)
    tongue += box(-5.5, 8, -6.5, 5.5, 9.5, 1, TONGUE)
    tongue += box(-6, 5.5, 4, 6, 7, 6.5, TONGUE)
    return fixed, upper, tongue


# eyes sit on the forehead face (z = 3) of the skull; positions are for the +x eye (mirrored for -x)
EYE_CENTER = (7.2, 21.2, 3.5)
EYE_WHITE_BOX = (-3.5, -3.2, -0.6, 3.5, 3.2, 0.6)
PUPIL_CENTER = (-0.4, -0.2, 0.55)
PUPIL_BOX = (-2.4, -2.5, 0.0, 2.4, 2.5, 0.6)
SHINE_BOX = (-1.8, 0.6, 0.6, -0.4, 2.0, 1.0)
SHINE2_BOX = (0.6, -1.6, 0.6, 1.5, -0.7, 1.0)

# lower teeth: U-shaped path on the red floor (must match CrocodileToothHitbox.java)
TOOTH_COUNT = 12
SIDE_X, Z_BACK, Z_FRONT = 9.5, -3.5, 12.0
TOOTH_RX, TOOTH_RY, TOOTH_CY = 1.5, 2.0, 7.5    # voxels (floor top is 5.5)


def lower_teeth():
    side = Z_FRONT - Z_BACK
    front = 2 * SIDE_X
    total = 2 * side + front
    out = []
    for i in range(TOOTH_COUNT):
        t = total * i / (TOOTH_COUNT - 1)
        if t <= side:
            x, z = -SIDE_X, Z_BACK + t
        elif t <= side + front:
            x, z = -SIDE_X + (t - side), Z_FRONT
        else:
            x, z = SIDE_X, Z_FRONT - (t - side - front)
        out.append((x - TOOTH_RX, TOOTH_CY - TOOTH_RY, z - TOOTH_RX, x + TOOTH_RX, TOOTH_CY + TOOTH_RY, z + TOOTH_RX, TOOTH))
    return out


# ------------------------------------------------------------------ java emitter
def fmt(v):
    s = ("%.4f" % v).rstrip("0").rstrip(".")
    return (s if s not in ("-0", "") else "0") + "F"


def java_array(name, boxes):
    names = NAMES
    lines = ["    private static final CrocodileBox[] %s = {" % name]
    for i, b in enumerate(boxes):
        args = ", ".join(fmt(v) for v in b[:6]) + ", " + names[b[6]]
        lines.append("            new CrocodileBox(%s)%s" % (args, "," if i < len(boxes) - 1 else ""))
    lines.append("    };")
    return "\n".join(lines)


# ------------------------------------------------------------------ preview renderer
# baked shading: light from above / front / +x.  shade = 0.74 + 0.32 * dot(n, L), clamped to >= 0.5
LIGHT = (0.301, 0.823, 0.482)
FACE_N = {"top": (0, 1, 0), "bottom": (0, -1, 0), "pz": (0, 0, 1), "nz": (0, 0, -1), "px": (1, 0, 0), "nx": (-1, 0, 0)}
AO_BOTTOM = 0.62


def shade_for(face, tilt_deg=0.0):
    nx, ny, nz = FACE_N[face]
    a = math.radians(-tilt_deg)
    ny, nz = ny * math.cos(a) - nz * math.sin(a), ny * math.sin(a) + nz * math.cos(a)
    d = nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2]
    return max(0.38, min(1.0, 0.62 + 0.42 * d))



def box_faces(b):
    x0, y0, z0, x1, y1, z1, c = b
    return [
        ("top", [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], c),
        ("bottom", [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], c),
        ("pz", [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], c),
        ("nz", [(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], c),
        ("px", [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)], c),
        ("nx", [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], c),
    ]


FLAT = {EYE_WHITE, PUPIL, EYE_RED}


def rot_x(p, deg, pivot):
    a = math.radians(-deg)
    y, z = p[1] - pivot[1], p[2] - pivot[2]
    return (p[0], pivot[1] + y * math.cos(a) - z * math.sin(a), pivot[2] + y * math.sin(a) + z * math.cos(a))


def render(boxes_groups, yaw, pitch, size=(900, 720), scale=15.0, center=(0, 12, -6), ss=2, bg=(52, 52, 60)):
    W, H = size[0] * ss, size[1] * ss
    img = np.zeros((H, W, 3), dtype=np.float32)
    img[:] = bg
    zbuf = np.full((H, W), 1e9, dtype=np.float32)
    cy, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def project(p):
        x, y, z = p[0] - center[0], p[1] - center[1], p[2] - center[2]
        x, z = -x, -z                                      # yaw 0 = camera in front of the snout
        x, z = x * cy + z * sy_, -x * sy_ + z * cy        # yaw around Y
        y, z = y * cp + z * sp, z * cp - y * sp           # pitch (positive = camera above, looking down)
        return (W / 2 + x * scale * ss, H / 2 - y * scale * ss, z)

    def tri(a, b, c, col, depth_bias=0.0):
        xs, ys = [a[0], b[0], c[0]], [a[1], b[1], c[1]]
        x0, x1 = max(0, int(min(xs))), min(W - 1, int(max(xs)) + 1)
        y0, y1 = max(0, int(min(ys))), min(H - 1, int(max(ys)) + 1)
        if x0 > x1 or y0 > y1:
            return
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        d = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
        if abs(d) < 1e-9:
            return
        l1 = ((b[1] - c[1]) * (gx - c[0]) + (c[0] - b[0]) * (gy - c[1])) / d
        l2 = ((c[1] - a[1]) * (gx - c[0]) + (a[0] - c[0]) * (gy - c[1])) / d
        l3 = 1 - l1 - l2
        m = (l1 >= 0) & (l2 >= 0) & (l3 >= 0)
        z = l1 * a[2] + l2 * b[2] + l3 * c[2] - depth_bias
        sub = zbuf[y0:y1 + 1, x0:x1 + 1]
        win = m & (z < sub)
        sub[win] = z[win]
        if callable(col):
            cols = col(l1, l2, l3)
            img[y0:y1 + 1, x0:x1 + 1][win] = cols[win]
        else:
            img[y0:y1 + 1, x0:x1 + 1][win] = col

    for boxes, tf, tilt in boxes_groups:
        for b in boxes:
            c = b[6]
            for name, quad, _ in box_faces(b):
                pts = [tf(p) for p in quad]
                base = np.array(RGB.get(c, (255, 0, 255)), dtype=np.float32)
                shade = shade_for(name, tilt)
                if c in FLAT:
                    shade = 1.0
                pp = [project(p) for p in pts]
                if name in ("top", "bottom") or c in FLAT:
                    col = np.clip(base * shade, 0, 255)
                    tri(pp[0], pp[1], pp[2], col)
                    tri(pp[0], pp[2], pp[3], col)
                else:
                    cb = np.clip(base * shade * AO_BOTTOM, 0, 255)
                    ct = np.clip(base * shade, 0, 255)
                    # quad verts: 0,1 bottom, 2,3 top
                    def grad(i0, i1, i2):
                        def f(l1, l2, l3):
                            t = (l1 * (0 if i0 < 2 else 1) + l2 * (0 if i1 < 2 else 1) + l3 * (0 if i2 < 2 else 1))
                            return cb[None, None, :] * (1 - t[..., None]) + ct[None, None, :] * t[..., None]
                        return f
                    tri(pp[0], pp[1], pp[2], grad(0, 1, 2))
                    tri(pp[0], pp[2], pp[3], grad(0, 2, 3))
    out = (np.clip(img, 0, 255)).astype(np.uint8)
    im = Image.fromarray(out)
    return im.resize(size, Image.LANCZOS)


def pose_groups(mouth_deg=50.0, tongue_deg=2.0, ground_shadow=False):
    fixed, upper, tongue = build()
    teeth = lower_teeth()
    groups = []
    if ground_shadow:
        sh = [(-14, 0.0, -28, 14, 0.15, 13, GRAY), (-16.5, 0, -22, -14, 0.15, 8, GRAY), (14, 0, -22, 16.5, 0.15, 8, GRAY),
              (-10, 0, 13, 10, 0.15, 18, GRAY), (-8, 0, -34, 8, 0.15, -28, GRAY)]
        RGB[GRAY] = (24, 30, 26)
        groups.append((sh, lambda p: (p[0], p[1] - 0.02, p[2]), 0.0))
    groups.append((fixed, lambda p: p, 0.0))
    groups.append((teeth, lambda p: p, 0.0))
    groups.append((tongue, lambda p: rot_x(p, tongue_deg, TONGUE_PIVOT), tongue_deg))

    def up(p):
        return rot_x(p, mouth_deg, HINGE)

    groups.append((upper, up, mouth_deg))
    # eyes
    for side in (1, -1):
        def eye_tf(p, side=side):
            return up((EYE_CENTER[0] * side + p[0] * side, EYE_CENTER[1] + p[1], EYE_CENTER[2] + p[2]))
        eb = [EYE_WHITE_BOX + (EYE_WHITE,)]
        px, py, pz = PUPIL_CENTER
        pb = tuple(PUPIL_BOX[i] + (px, py, pz)[i % 3] for i in range(6)) + (PUPIL,)
        sb = tuple(SHINE_BOX[i] + (px, py, 0.0)[i % 3] for i in range(6)) + (EYE_WHITE,)
        sb = (SHINE_BOX[0] + px, SHINE_BOX[1] + py, SHINE_BOX[2] + pz - 0.0, SHINE_BOX[3] + px, SHINE_BOX[4] + py, SHINE_BOX[5] + pz, EYE_WHITE)
        # mirrored x ranges need min/max ordering
        def fix(b):
            return (b[0], b[1], b[2], b[3], b[4], b[5], b[6])
        s2 = (SHINE2_BOX[0] + px, SHINE2_BOX[1] + py, SHINE2_BOX[2] + pz, SHINE2_BOX[3] + px, SHINE2_BOX[4] + py, SHINE2_BOX[5] + pz, EYE_WHITE)
        groups.append(([fix(x) for x in eb + [pb, sb, s2]], eye_tf, mouth_deg))
    return groups


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else "java"
    if cmd == "java":
        f, u, t = build()
        print(java_array("FIXED", f)); print(); print(java_array("UPPER", u)); print(); print(java_array("TONGUE_BOXES", t))
    else:
        out = sys.argv[2] if len(sys.argv) > 2 else "preview.png"
        views = [
            ("three-quarter", dict(yaw=-35, pitch=28, scale=11, center=(0, 10, 2)), 50),
            ("front", dict(yaw=0, pitch=14, scale=11, center=(0, 11, 2)), 50),
            ("side", dict(yaw=-90, pitch=12, scale=10, center=(0, 11, -6)), 50),
            ("gui", dict(yaw=16, pitch=30, scale=13, center=(0, 10, 3)), 66),
        ]
        ims = [render(pose_groups(mouth), size=(640, 520), **kw) for _, kw, mouth in views]
        sheet = Image.new("RGB", (1280, 1040))
        for i, im in enumerate(ims):
            sheet.paste(im, ((i % 2) * 640, (i // 2) * 520))
        sheet.save(out)
        print("saved", out)
