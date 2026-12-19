import os, json, zlib, struct, math, random

RES = r"D:\WHITEOUT-frosted-ui\gradle\src\main\resources"
TEX_DIR = os.path.join(RES, "assets", "whiteout", "textures", "prop")
MOD_B = os.path.join(RES, "assets", "whiteout", "models", "block")
MOD_I = os.path.join(RES, "assets", "whiteout", "models", "item")
BS_DIR = os.path.join(RES, "assets", "whiteout", "blockstates")
LT_DIR = os.path.join(RES, "data", "whiteout", "loot_table", "blocks")

for d in (TEX_DIR, MOD_B, MOD_I, BS_DIR, LT_DIR):
    os.makedirs(d, exist_ok=True)

def save_png(path, w, h, pixels):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = pixels[y * w + x]
            raw.extend((max(0,min(255,int(r))), max(0,min(255,int(g))), max(0,min(255,int(b))), max(0,min(255,int(a)))))
    def chunk(ctype, data):
        c = ctype + data
        return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xffffffff)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

def make_canvas(w, h, fill=(0,0,0,255)):
    return [fill for _ in range(w * h)]

def set_px(buf, w, h, x, y, col):
    if 0 <= x < w and 0 <= y < h:
        buf[y * w + x] = col

def rect(buf, w, h, x0, y0, x1, y1, col):
    for y in range(y0, y1):
        for x in range(x0, x1):
            set_px(buf, w, h, x, y, col)

def noise_rect(buf, w, h, x0, y0, x1, y1, base, amp, rng):
    r0,g0,b0,a0 = base
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = rng.randint(-amp, amp)
            set_px(buf, w, h, x, y, (r0+d, g0+d, b0+d, a0))

def line(buf, w, h, x0, y0, x1, y1, col, dash=0):
    dx = x1 - x0; dy = y1 - y0
    steps = max(abs(dx), abs(dy), 1)
    for i in range(steps + 1):
        if dash and (i // dash) % 2 == 1:
            continue
        x = round(x0 + dx * i / steps)
        y = round(y0 + dy * i / steps)
        set_px(buf, w, h, x, y, col)

def write_json(path, obj):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")

def box(fr, to, tex_map, uv=None, rot=None):
    faces = {}
    for face in ("north", "east", "south", "west", "up", "down"):
        if face not in tex_map:
            continue
        fobj = {"texture": tex_map[face]}
        if uv and face in uv:
            fobj["uv"] = uv[face]
        faces[face] = fobj
    el = {"from": fr, "to": to, "faces": faces}
    if rot:
        el["rotation"] = rot
    return el

def all_faces(t, uv=None):
    m = {f: t for f in ("north", "east", "south", "west", "up", "down")}
    u = {f: uv for f in m} if uv else None
    return m, u

# =========================================================================
# 1. RADIO RECEIVER TEXTURES & MODELS
# =========================================================================
rng = random.Random(101)
radio_body = make_canvas(16, 16, (78, 84, 79, 255))
noise_rect(radio_body, 16, 16, 0, 0, 16, 16, (78, 84, 79, 255), 8, rng)
for i in range(16):
    set_px(radio_body, 16, 16, i, 0, (104, 110, 104, 255))
    set_px(radio_body, 16, 16, i, 15, (50, 54, 51, 255))
    set_px(radio_body, 16, 16, 0, i, (94, 100, 94, 255))
    set_px(radio_body, 16, 16, 15, i, (52, 56, 53, 255))
for px, py in [(2,13),(3,13),(12,14),(13,12),(1,11),(14,3)]:
    set_px(radio_body, 16, 16, px, py, (108, 72, 48, 255))
for px, py in [(1,1),(14,1),(1,14),(14,14)]:
    set_px(radio_body, 16, 16, px, py, (44, 47, 45, 255))
save_png(os.path.join(TEX_DIR, "radio_body.png"), 16, 16, radio_body)

grille = make_canvas(16, 16, (60, 64, 60, 255))
for y in range(16):
    if y % 2 == 1:
        rect(grille, 16, 16, 1, y, 15, y+1, (26, 28, 27, 255))
    else:
        noise_rect(grille, 16, 16, 1, y, 15, y+1, (72, 76, 72, 255), 5, rng)
save_png(os.path.join(TEX_DIR, "radio_grille.png"), 16, 16, grille)

dark_metal = make_canvas(16, 16, (44, 47, 49, 255))
noise_rect(dark_metal, 16, 16, 0, 0, 16, 16, (46, 49, 51, 255), 7, rng)
for y in range(0, 16, 4):
    rect(dark_metal, 16, 16, 0, y, 16, y+1, (64, 68, 70, 255))
save_png(os.path.join(TEX_DIR, "radio_metal_dark.png"), 16, 16, dark_metal)

dial_styles = {
    "off":          ((34, 38, 36, 255), (90, 94, 88, 255), (150, 72, 58, 255), (42, 32, 32, 255)),
    "on":           ((138, 108, 56, 255), (230, 198, 128, 255), (210, 64, 42, 255), (225, 165, 55, 255)),
    "signal":       ((66, 128, 92, 255), (185, 245, 200, 255), (255, 92, 52, 255), (72, 235, 118, 255)),
    "interference": ((124, 58, 42, 255), (235, 145, 95, 255), (255, 225, 160, 255), (235, 62, 42, 255)),
}
for st, (bg, ticks, needle, led) in dial_styles.items():
    dial = make_canvas(32, 16, bg)
    noise_rect(dial, 32, 16, 1, 1, 31, 15, bg, 10, rng)
    if st == "interference":
        for _ in range(55):
            set_px(dial, 32, 16, rng.randint(1,30), rng.randint(1,14), (245, 210, 150, 255) if rng.random()>0.5 else (45, 28, 24, 255))
    for x in range(32):
        set_px(dial, 32, 16, x, 0, (28, 30, 29, 255))
        set_px(dial, 32, 16, x, 15, (28, 30, 29, 255))
    for y in range(16):
        set_px(dial, 32, 16, 0, y, (28, 30, 29, 255))
        set_px(dial, 32, 16, 31, y, (28, 30, 29, 255))
    for x in range(3, 29, 2):
        h_t = 4 if x % 4 == 1 else 2
        rect(dial, 32, 16, x, 14-h_t, x+1, 14, ticks)
    rect(dial, 32, 16, 3, 7, 29, 8, ticks)
    nx = {"off": 9, "on": 14, "signal": 21, "interference": 25}[st]
    rect(dial, 32, 16, nx, 2, nx+1, 14, needle)
    save_png(os.path.join(TEX_DIR, f"radio_dial_{st}.png"), 32, 16, dial)

    led_tex = make_canvas(8, 8, led)
    for y in range(8):
        for x in range(8):
            if (x in (0,7) or y in (0,7)):
                led_tex[y*8+x] = (32, 34, 34, 255)
            elif x in (2,3) and y in (2,3) and st != "off":
                led_tex[y*8+x] = (min(255, led[0]+65), min(255, led[1]+65), min(255, led[2]+65), 255)
    save_png(os.path.join(TEX_DIR, f"radio_led_{st}.png"), 8, 8, led_tex)

    els = [
        box([2.3, 0, 5.3], [3.5, 0.5, 6.5], *all_faces("#dark")),
        box([12.5, 0, 5.3], [13.7, 0.5, 6.5], *all_faces("#dark")),
        box([2.3, 0, 9.5], [3.5, 0.5, 10.7], *all_faces("#dark")),
        box([12.5, 0, 9.5], [13.7, 0.5, 10.7], *all_faces("#dark")),
        box([2, 0.5, 5], [14, 7.0, 11], *all_faces("#body")),
        box([2.3, 0.8, 4.75], [13.7, 6.7, 5.0], *all_faces("#dark")),
        box([2.8, 1.3, 4.65], [7.9, 6.2, 4.85], {"north":"#grille","south":"#dark","east":"#dark","west":"#dark","up":"#dark","down":"#dark"}),
        box([8.4, 3.6, 4.65], [13.2, 6.0, 4.85], {"north":"#dial","south":"#dark","east":"#dark","west":"#dark","up":"#dark","down":"#dark"}),
        box([8.7, 1.5, 4.0], [10.1, 2.9, 4.75], *all_faces("#dark")),
        box([11.3, 1.5, 4.0], [12.7, 2.9, 4.75], *all_faces("#dark")),
        box([12.4, 6.05, 4.55], [13.1, 6.55, 4.85], *all_faces("#led")),
        box([3.2, 7.0, 7.5], [3.8, 8.2, 8.5], *all_faces("#dark")),
        box([12.2, 7.0, 7.5], [12.8, 8.2, 8.5], *all_faces("#dark")),
        box([3.2, 7.9, 7.5], [12.8, 8.4, 8.5], *all_faces("#dark")),
        box([12.4, 7.0, 9.6], [13.1, 8.0, 10.3], *all_faces("#dark")),
        box([12.55, 7.8, 9.75], [12.95, 14.5, 10.15], *all_faces("#body"), rot={"origin":[12.75,7.8,9.95],"axis":"x","angle":22.5}),
        box([12.45, 14.1, 12.1], [13.05, 14.7, 12.7], *all_faces("#dark")),
    ]
    model = {
        "credit": "WHITEOUT interactive prop model",
        "textures": {
            "body": "whiteout:prop/radio_body",
            "grille": "whiteout:prop/radio_grille",
            "dark": "whiteout:prop/radio_metal_dark",
            "dial": f"whiteout:prop/radio_dial_{st}",
            "led": f"whiteout:prop/radio_led_{st}",
            "particle": "whiteout:prop/radio_body",
        },
        "elements": els,
        "display": {
            "gui": {"rotation":[25, 225, 0], "translation":[0, 1, 0], "scale":[0.85, 0.85, 0.85]},
            "ground": {"translation":[0, 3, 0], "scale":[0.6, 0.6, 0.6]},
            "thirdperson_righthand": {"rotation":[70, 45, 0], "translation":[0, 2.5, 0], "scale":[0.55, 0.55, 0.55]},
            "firstperson_righthand": {"rotation":[0, 45, 0], "translation":[0, 1, 0], "scale":[0.6, 0.6, 0.6]},
        },
    }
    write_json(os.path.join(MOD_B, f"radio_receiver_{st}.json"), model)

write_json(os.path.join(MOD_I, "radio_receiver.json"), {"parent": "whiteout:block/radio_receiver_on"})

variants = {}
rot_map = {"north": 0, "east": 90, "south": 180, "west": 270}
for f, y in rot_map.items():
    for st in dial_styles:
        entry = {"model": f"whiteout:block/radio_receiver_{st}"}
        if y: entry["y"] = y
        variants[f"facing={f},state={st}"] = entry
write_json(os.path.join(BS_DIR, "radio_receiver.json"), {"variants": variants})

# =========================================================================
# 2. ELECTRICAL TRANSFORMER TEXTURES & MODELS
# =========================================================================
rng = random.Random(202)
tr_tank = make_canvas(32, 32, (68, 76, 82, 255))
noise_rect(tr_tank, 32, 32, 0, 0, 32, 32, (68, 76, 82, 255), 9, rng)
rect(tr_tank, 32, 32, 0, 0, 32, 1, (96, 104, 110, 255))
rect(tr_tank, 32, 32, 0, 31, 32, 32, (42, 46, 50, 255))
rect(tr_tank, 32, 32, 15, 0, 16, 32, (48, 52, 56, 255))
for rx in (3, 4, 14, 15, 24, 25, 26):
    ry_len = rng.randint(5, 14)
    for ry in range(32 - ry_len, 32):
        set_px(tr_tank, 32, 32, rx, ry, (108 + rng.randint(-12,12), 68 + rng.randint(-10,10), 44 + rng.randint(-8,8), 255))
for rx in (2, 13, 17, 29):
    for ry in (2, 10, 20, 28):
        set_px(tr_tank, 32, 32, rx, ry, (40, 44, 48, 255))
save_png(os.path.join(TEX_DIR, "transformer_tank.png"), 32, 32, tr_tank)

tr_fin = make_canvas(16, 16, (52, 58, 63, 255))
for x in range(16):
    col = (38, 42, 46, 255) if x % 3 == 0 else (66, 73, 78, 255)
    for y in range(16):
        d = rng.randint(-6, 6)
        set_px(tr_fin, 16, 16, x, y, (col[0]+d, col[1]+d, col[2]+d, 255))
save_png(os.path.join(TEX_DIR, "transformer_fin.png"), 16, 16, tr_fin)

tr_cer = make_canvas(16, 16, (214, 208, 194, 255))
noise_rect(tr_cer, 16, 16, 0, 0, 16, 16, (212, 206, 192, 255), 8, rng)
for y in (3, 7, 11):
    rect(tr_cer, 16, 16, 0, y, 16, y+1, (148, 140, 128, 255))
save_png(os.path.join(TEX_DIR, "transformer_ceramic.png"), 16, 16, tr_cer)

tr_warn = make_canvas(16, 16, (206, 164, 48, 255))
noise_rect(tr_warn, 16, 16, 0, 0, 16, 16, (206, 164, 48, 255), 8, rng)
for i in range(16):
    set_px(tr_warn, 16, 16, i, 0, (28, 28, 28, 255))
    set_px(tr_warn, 16, 16, i, 15, (28, 28, 28, 255))
    set_px(tr_warn, 16, 16, 0, i, (28, 28, 28, 255))
    set_px(tr_warn, 16, 16, 15, i, (28, 28, 28, 255))
line(tr_warn, 16, 16, 8, 2, 2, 13, (28, 28, 28, 255))
line(tr_warn, 16, 16, 8, 2, 14, 13, (28, 28, 28, 255))
line(tr_warn, 16, 16, 2, 13, 14, 13, (28, 28, 28, 255))
for px, py in [(8,5),(7,6),(7,7),(8,7),(9,7),(8,8),(8,9),(7,10),(8,11)]:
    set_px(tr_warn, 16, 16, px, py, (26, 26, 26, 255))
save_png(os.path.join(TEX_DIR, "transformer_warning.png"), 16, 16, tr_warn)

tr_cop = make_canvas(16, 16, (152, 96, 62, 255))
noise_rect(tr_cop, 16, 16, 0, 0, 16, 16, (152, 96, 62, 255), 10, rng)
save_png(os.path.join(TEX_DIR, "transformer_copper.png"), 16, 16, tr_cop)

tr_statuses = {
    "deenergized": (40, 44, 42, 255),
    "energized":   (88, 224, 128, 255),
    "faulty":      (236, 76, 44, 255),
}
for st, scol in tr_statuses.items():
    st_tex = make_canvas(8, 8, scol)
    for i in range(8):
        set_px(st_tex, 8, 8, i, 0, (24, 26, 28, 255))
        set_px(st_tex, 8, 8, i, 7, (24, 26, 28, 255))
        set_px(st_tex, 8, 8, 0, i, (24, 26, 28, 255))
        set_px(st_tex, 8, 8, 7, i, (24, 26, 28, 255))
    save_png(os.path.join(TEX_DIR, f"transformer_status_{st}.png"), 8, 8, st_tex)

    els = [
        box([0.5, 0, 2.0], [15.5, 1.5, 4.0], *all_faces("#dark")),
        box([0.5, 0, 12.0], [15.5, 1.5, 14.0], *all_faces("#dark")),
        box([1.0, 1.5, 2.5], [15.0, 2.2, 13.5], *all_faces("#dark")),
        box([2.2, 2.2, 3.2], [13.8, 15.2, 12.8], *all_faces("#tank")),
        box([1.8, 15.2, 2.8], [14.2, 16.2, 13.2], *all_faces("#dark")),
        box([0.6, 3.2, 3.8], [2.2, 14.2, 4.8], *all_faces("#fin")),
        box([0.6, 3.2, 6.0], [2.2, 14.2, 7.0], *all_faces("#fin")),
        box([0.6, 3.2, 8.2], [2.2, 14.2, 9.2], *all_faces("#fin")),
        box([0.6, 3.2, 10.4], [2.2, 14.2, 11.4], *all_faces("#fin")),
        box([13.8, 3.2, 3.8], [15.4, 14.2, 4.8], *all_faces("#fin")),
        box([13.8, 3.2, 6.0], [15.4, 14.2, 7.0], *all_faces("#fin")),
        box([13.8, 3.2, 8.2], [15.4, 14.2, 9.2], *all_faces("#fin")),
        box([13.8, 3.2, 10.4], [15.4, 14.2, 11.4], *all_faces("#fin")),
        box([4.0, 3.2, 12.8], [5.2, 14.2, 14.0], *all_faces("#fin")),
        box([7.4, 3.2, 12.8], [8.6, 14.2, 14.0], *all_faces("#fin")),
        box([10.8, 3.2, 12.8], [12.0, 14.2, 14.0], *all_faces("#fin")),
        box([4.2, 5.0, 2.3], [11.8, 12.0, 3.2], *all_faces("#dark")),
        box([5.4, 7.0, 2.15], [10.6, 11.0, 2.3], {"north":"#warn","south":"#dark","east":"#dark","west":"#dark","up":"#dark","down":"#dark"}),
        box([7.2, 5.4, 2.05], [8.8, 6.5, 2.3], *all_faces("#status")),
        box([3.2, 16.2, 7.0], [5.2, 20.0, 9.0], *all_faces("#ceramic")),
        box([2.8, 17.5, 6.6], [5.6, 18.2, 9.4], *all_faces("#ceramic")),
        box([3.7, 20.0, 7.5], [4.7, 21.6, 8.5], *all_faces("#copper")),
        box([7.0, 16.2, 7.0], [9.0, 20.0, 9.0], *all_faces("#ceramic")),
        box([6.6, 17.5, 6.6], [9.4, 18.2, 9.4], *all_faces("#ceramic")),
        box([7.5, 20.0, 7.5], [8.5, 21.6, 8.5], *all_faces("#copper")),
        box([10.8, 16.2, 7.0], [12.8, 20.0, 9.0], *all_faces("#ceramic")),
        box([10.4, 17.5, 6.6], [13.2, 18.2, 9.4], *all_faces("#ceramic")),
        box([11.3, 20.0, 7.5], [12.3, 21.6, 8.5], *all_faces("#copper")),
        box([14.2, 11.5, 11.6], [15.4, 13.0, 12.6], *all_faces("#dark")),
        box([14.6, 2.2, 11.8], [15.3, 11.5, 12.5], *all_faces("#dark")),
    ]
    model = {
        "credit": "WHITEOUT interactive prop model",
        "textures": {
            "tank": "whiteout:prop/transformer_tank",
            "fin": "whiteout:prop/transformer_fin",
            "ceramic": "whiteout:prop/transformer_ceramic",
            "warn": "whiteout:prop/transformer_warning",
            "copper": "whiteout:prop/transformer_copper",
            "dark": "whiteout:prop/radio_metal_dark",
            "status": f"whiteout:prop/transformer_status_{st}",
            "particle": "whiteout:prop/transformer_tank",
        },
        "elements": els,
        "display": {
            "gui": {"rotation":[25, 225, 0], "translation":[0, -1.5, 0], "scale":[0.55, 0.55, 0.55]},
            "ground": {"translation":[0, 2, 0], "scale":[0.35, 0.35, 0.35]},
            "thirdperson_righthand": {"rotation":[75, 45, 0], "translation":[0, 2, 0], "scale":[0.32, 0.32, 0.32]},
            "firstperson_righthand": {"rotation":[0, 45, 0], "scale":[0.35, 0.35, 0.35]},
        },
    }
    write_json(os.path.join(MOD_B, f"electrical_transformer_{st}.json"), model)

write_json(os.path.join(MOD_I, "electrical_transformer.json"), {"parent": "whiteout:block/electrical_transformer_energized"})

variants = {}
for f, y in rot_map.items():
    for st in tr_statuses:
        entry = {"model": f"whiteout:block/electrical_transformer_{st}"}
        if y: entry["y"] = y
        variants[f"facing={f},state={st}"] = entry
write_json(os.path.join(BS_DIR, "electrical_transformer.json"), {"variants": variants})

# =========================================================================
# 3. FOREST WALL MAP TEXTURES & MODELS
# =========================================================================
rng = random.Random(303)
frame_tex = make_canvas(16, 16, (78, 56, 38, 255))
noise_rect(frame_tex, 16, 16, 0, 0, 16, 16, (78, 56, 38, 255), 8, rng)
for y in range(0, 16, 4):
    rect(frame_tex, 16, 16, 0, y, 16, y+1, (62, 44, 30, 255))
save_png(os.path.join(TEX_DIR, "map_frame.png"), 16, 16, frame_tex)

def build_map_tex(route_key):
    w, h = 48, 36
    mrng = random.Random(303)
    buf = make_canvas(w, h, (206, 194, 162, 255))
    noise_rect(buf, w, h, 0, 0, w, h, (204, 192, 160, 255), 10, mrng)
    for x in range(w):
        set_px(buf, w, h, x, 18, (176, 164, 134, 255))
    for y in range(h):
        set_px(buf, w, h, 24, y, (176, 164, 134, 255))
    for i in range(6, 42):
        y1 = int(9 + math.sin(i * 0.22) * 2.5)
        y2 = int(26 + math.cos(i * 0.18) * 2.5)
        set_px(buf, w, h, i, y1, (164, 150, 120, 255))
        set_px(buf, w, h, i, y2, (164, 150, 120, 255))
    for cx, cy, rad in [(10, 9, 5), (35, 11, 6), (12, 26, 4), (37, 25, 5), (23, 7, 3)]:
        for dy in range(-rad, rad+1):
            for dx in range(-rad, rad+1):
                if dx*dx + dy*dy <= rad*rad and mrng.random() > 0.22:
                    set_px(buf, w, h, cx+dx, cy+dy, (124+mrng.randint(-12,10), 138+mrng.randint(-10,10), 104+mrng.randint(-8,8), 255))
    for dy in range(-3, 4):
        for dx in range(-5, 6):
            if (dx/5.0)**2 + (dy/3.0)**2 <= 1.0:
                set_px(buf, w, h, 14+dx, 22+dy, (112, 138, 152, 255))
    line(buf, w, h, 19, 22, 28, 29, (112, 138, 152, 255))
    line(buf, w, h, 28, 29, 44, 31, (112, 138, 152, 255))
    rect(buf, w, h, 22, 16, 25, 19, (68, 52, 44, 255))
    if route_key in ("route_1", "all"):
        col = (188, 46, 42, 255)
        line(buf, w, h, 23, 16, 25, 9, col, dash=2)
        line(buf, w, h, 25, 9, 31, 5, col, dash=2)
        rect(buf, w, h, 30, 4, 33, 7, col)
    if route_key in ("route_2", "all"):
        col = (44, 88, 168, 255)
        line(buf, w, h, 25, 17, 34, 17, col, dash=2)
        line(buf, w, h, 34, 17, 41, 13, col, dash=2)
        rect(buf, w, h, 40, 12, 43, 15, col)
    if route_key in ("route_3", "all"):
        col = (212, 148, 34, 255)
        line(buf, w, h, 22, 18, 17, 27, col, dash=2)
        line(buf, w, h, 17, 27, 8, 24, col, dash=2)
        rect(buf, w, h, 7, 23, 10, 26, col)
    rect(buf, w, h, 36, 29, 45, 34, (186, 174, 144, 255))
    rect(buf, w, h, 37, 31, 44, 32, (88, 76, 62, 255))
    return buf

routes = ("none", "route_1", "route_2", "route_3", "all")
for rt in routes:
    save_png(os.path.join(TEX_DIR, f"forest_wall_map_{rt}.png"), 48, 36, build_map_tex(rt))
    els = [
        box([1.0, 2.0, 14.5], [15.0, 14.0, 15.2], {"north":"#map","south":"#frame","east":"#frame","west":"#frame","up":"#frame","down":"#frame"}),
        box([0.0, 14.0, 14.0], [16.0, 15.0, 16.0], *all_faces("#frame")),
        box([0.0, 1.0, 14.0], [16.0, 2.0, 16.0], *all_faces("#frame")),
        box([0.0, 2.0, 14.0], [1.0, 14.0, 16.0], *all_faces("#frame")),
        box([15.0, 2.0, 14.0], [16.0, 14.0, 16.0], *all_faces("#frame")),
        box([0.0, 13.5, 13.9], [1.5, 15.0, 14.2], *all_faces("#dark")),
        box([14.5, 13.5, 13.9], [16.0, 15.0, 14.2], *all_faces("#dark")),
        box([0.0, 1.0, 13.9], [1.5, 2.5, 14.2], *all_faces("#dark")),
        box([14.5, 1.0, 13.9], [16.0, 2.5, 14.2], *all_faces("#dark")),
    ]
    model = {
        "credit": "WHITEOUT interactive prop model",
        "textures": {
            "map": f"whiteout:prop/forest_wall_map_{rt}",
            "frame": "whiteout:prop/map_frame",
            "dark": "whiteout:prop/radio_metal_dark",
            "particle": "whiteout:prop/map_frame",
        },
        "elements": els,
        "display": {
            "gui": {"rotation":[15, 200, 0], "translation":[0, 0, 2], "scale":[0.75, 0.75, 0.75]},
            "ground": {"translation":[0, 3, -3], "scale":[0.45, 0.45, 0.45]},
            "thirdperson_righthand": {"rotation":[0, 180, 0], "translation":[0, 1, -2], "scale":[0.5, 0.5, 0.5]},
            "firstperson_righthand": {"rotation":[0, 180, 0], "translation":[0, 1, -2], "scale":[0.55, 0.55, 0.55]},
        },
    }
    write_json(os.path.join(MOD_B, f"forest_wall_map_{rt}.json"), model)

write_json(os.path.join(MOD_I, "forest_wall_map.json"), {"parent": "whiteout:block/forest_wall_map_route_1"})

variants = {}
for f, y in rot_map.items():
    for rt in routes:
        entry = {"model": f"whiteout:block/forest_wall_map_{rt}"}
        if y: entry["y"] = y
        variants[f"facing={f},route={rt}"] = entry
write_json(os.path.join(BS_DIR, "forest_wall_map.json"), {"variants": variants})

# =========================================================================
# 4. STEAMING MUG TEXTURES & MODEL
# =========================================================================
rng = random.Random(404)
mug_ext = make_canvas(16, 16, (92, 114, 122, 255))
noise_rect(mug_ext, 16, 16, 0, 0, 16, 16, (92, 114, 122, 255), 8, rng)
rect(mug_ext, 16, 16, 0, 6, 16, 9, (196, 192, 178, 255))
rect(mug_ext, 16, 16, 0, 0, 16, 2, (48, 52, 56, 255))
for px, py in [(4,1),(11,2),(12,13),(3,12)]:
    set_px(mug_ext, 16, 16, px, py, (64, 52, 46, 255))
save_png(os.path.join(TEX_DIR, "steaming_mug_body.png"), 16, 16, mug_ext)

mug_liq = make_canvas(8, 8, (58, 36, 22, 255))
noise_rect(mug_liq, 8, 8, 0, 0, 8, 8, (58, 36, 22, 255), 6, rng)
save_png(os.path.join(TEX_DIR, "steaming_mug_coffee.png"), 8, 8, mug_liq)

mug_els = [
    box([5.5, 0, 5.5], [10.5, 0.8, 10.5], *all_faces("#mug")),
    box([5.5, 0.8, 5.5], [10.5, 4.6, 6.2], *all_faces("#mug")),
    box([5.5, 0.8, 9.8], [10.5, 4.6, 10.5], *all_faces("#mug")),
    box([5.5, 0.8, 6.2], [6.2, 4.6, 9.8], *all_faces("#mug")),
    box([9.8, 0.8, 6.2], [10.5, 4.6, 9.8], *all_faces("#mug")),
    box([5.4, 4.6, 5.4], [10.6, 5.0, 6.2], *all_faces("#dark")),
    box([5.4, 4.6, 9.8], [10.6, 5.0, 10.6], *all_faces("#dark")),
    box([5.4, 4.6, 6.2], [6.2, 5.0, 9.8], *all_faces("#dark")),
    box([9.8, 4.6, 6.2], [10.6, 5.0, 9.8], *all_faces("#dark")),
    box([6.2, 0.8, 6.2], [9.8, 4.0, 9.8], *all_faces("#coffee")),
    box([10.5, 3.5, 7.5], [12.0, 4.1, 8.5], *all_faces("#dark")),
    box([10.5, 1.2, 7.5], [12.0, 1.8, 8.5], *all_faces("#dark")),
    box([11.5, 1.8, 7.5], [12.1, 3.5, 8.5], *all_faces("#dark")),
]
write_json(os.path.join(MOD_B, "steaming_mug.json"), {
    "credit": "WHITEOUT interactive prop model",
    "textures": {
        "mug": "whiteout:prop/steaming_mug_body",
        "coffee": "whiteout:prop/steaming_mug_coffee",
        "dark": "whiteout:prop/radio_metal_dark",
        "particle": "whiteout:prop/steaming_mug_body",
    },
    "elements": mug_els,
    "display": {
        "gui": {"rotation":[30, 225, 0], "scale":[1.2, 1.2, 1.2]},
        "ground": {"translation":[0, 3, 0], "scale":[0.75, 0.75, 0.75]},
        "thirdperson_righthand": {"rotation":[75, 45, 0], "translation":[0, 2.5, 0], "scale":[0.65, 0.65, 0.65]},
        "firstperson_righthand": {"rotation":[0, 45, 0], "scale":[0.7, 0.7, 0.7]},
    },
})
write_json(os.path.join(MOD_I, "steaming_mug.json"), {"parent": "whiteout:block/steaming_mug"})

variants = {}
for f, y in rot_map.items():
    for sm in ("true", "false"):
        entry = {"model": "whiteout:block/steaming_mug"}
        if y: entry["y"] = y
        variants[f"facing={f},steaming={sm}"] = entry
write_json(os.path.join(BS_DIR, "steaming_mug.json"), {"variants": variants})

# =========================================================================
# 5. SURVIVAL LOOT TABLES
# =========================================================================
for bid in ("radio_receiver", "electrical_transformer", "forest_wall_map", "steaming_mug"):
    write_json(os.path.join(LT_DIR, f"{bid}.json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": f"whiteout:{bid}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })

print("OK: generated textures, 3D models, blockstates, and loot tables")
