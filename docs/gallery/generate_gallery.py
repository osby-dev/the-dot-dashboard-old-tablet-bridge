#!/usr/bin/env python3
"""Generate clean Monolith gallery mockups for The Dot Dashboard | old tablet bridge | MUSE PROJECT.

All posters, scenes and copy are fictional/original placeholders.
No personal data, real movie posters, or copyrighted frames are used.
"""
from pathlib import Path
import math
import random
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = Path(__file__).resolve().parent
FONT_DIR = ROOT.parent.parent / "app/assets/fonts"
W, H = 1280, 800
RED = (255, 30, 30)
WHITE = (245, 245, 242)
GRAY = (168, 168, 166)
DIM = (105, 105, 104)
BLACK = (8, 8, 9)
PANEL = (18, 18, 20, 218)
PANEL2 = (28, 28, 31, 225)
LINE = (72, 72, 74, 255)

def font(size, bold=False, dot=False):
    name = "DotGothic16-Regular.ttf" if dot else ("SpaceMono-Bold.ttf" if bold else "SpaceMono-Regular.ttf")
    return ImageFont.truetype(str(FONT_DIR / name), size)

def text_size(draw, text, f):
    box = draw.textbbox((0, 0), text, font=f)
    return box[2] - box[0], box[3] - box[1]

def draw_text(draw, xy, text, size=20, fill=WHITE, bold=False, dot=False, anchor="la", spacing=4):
    draw.multiline_text(xy, text, font=font(size, bold, dot), fill=fill, anchor=anchor, spacing=spacing)

def wrap(draw, text, f, max_width):
    words, lines, cur = text.split(), [], ""
    for word in words:
        trial = f"{cur} {word}".strip()
        if text_size(draw, trial, f)[0] <= max_width or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = word
    if cur:
        lines.append(cur)
    return "\n".join(lines)

def background(seed=7, glow=(900, 110), glow_strength=90):
    rnd = random.Random(seed)
    img = Image.new("RGB", (W, H), BLACK)
    px = img.load()
    gx, gy = glow
    for y in range(H):
        for x in range(0, W, 4):
            d = math.hypot(x - gx, y - gy)
            v = int(10 + glow_strength * math.exp(-(d / 520) ** 2) + 18 * math.exp(-(math.hypot(x-150,y-760)/620)**2))
            v = max(5, min(118, v))
            for dx in range(4):
                if x + dx < W:
                    px[x+dx, y] = (v, v, v+2)
    # sparse stars / dust
    overlay = Image.new("RGBA", (W, H), (0,0,0,0))
    d = ImageDraw.Draw(overlay)
    for _ in range(260):
        x, y = rnd.randrange(W), rnd.randrange(H)
        r = rnd.choice([1,1,1,2])
        a = rnd.randrange(28, 125)
        d.ellipse((x-r,y-r,x+r,y+r), fill=(255,255,255,a))
    img = Image.alpha_composite(img.convert("RGBA"), overlay)
    # film grain
    noise = Image.effect_noise((W,H), 18).convert("L")
    grain = Image.merge("RGBA", (noise, noise, noise, Image.new("L",(W,H),22)))
    return Image.alpha_composite(img, grain)

def rounded(draw, box, radius=26, fill=PANEL, outline=LINE, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)

def pill(draw, box, text, fill=(20,20,22,235), color=WHITE, outline=LINE, size=17, bold=True):
    rounded(draw, box, radius=(box[3]-box[1])//2, fill=fill, outline=outline)
    draw_text(draw, ((box[0]+box[2])/2, (box[1]+box[3])/2-1), text, size, color, bold, anchor="mm")

def top_bar(img, section="DASHBOARD"):
    d = ImageDraw.Draw(img)
    rounded(d, (24,20,1256,88), 34, (13,13,15,232), (82,82,84,255))
    d.ellipse((42,36,74,68), fill=RED)
    d.ellipse((53,47,63,57), fill=WHITE)
    draw_text(d, (88,34), "MUSE", 19, WHITE, True)
    draw_text(d, (88,57), section, 11, GRAY)
    draw_text(d, (300,52), "Pregúntale a Muse…", 20, (190,190,188), anchor="lm")
    pill(d, (1018,34,1132,74), "Hablar", RED, WHITE, RED, 17)
    pill(d, (1144,34,1238,74), "Escribir", (18,18,20,255), WHITE, LINE, 16)
    return d

def dots(draw, active=0, y=762):
    # discreet launcher dots, four pages
    total = 4*18 + 3*14
    x = (W-total)/2
    draw.rounded_rectangle((x-54,y-16,x+total+54,y+16), radius=16, fill=(8,8,9,190), outline=(58,58,60,255))
    draw_text(draw, (x-34,y-1), "‹", 22, GRAY, anchor="mm")
    for i in range(4):
        cx = x + i*32 + 9
        col = RED if i == active else (92,92,94)
        draw.ellipse((cx-6,y-6,cx+6,y+6), fill=col)
    draw_text(draw, (x+total+34,y-1), "›", 22, GRAY, anchor="mm")

def draw_play(draw, cx, cy, size=12, fill=WHITE):
    draw.polygon([(cx-size*0.55,cy-size),(cx-size*0.55,cy+size),(cx+size*0.85,cy)], fill=fill)

def section_label(draw, x, y, text, color=RED):
    draw_text(draw, (x,y), text.upper(), 15, color, True)

DOT_PATTERNS = {
    "browser": ["   .....   "," ..     .. "," .       . ",".    .    .",
                ".    .    .",". .. R .. .",".    .    .",".    .    .",
                " .       . "," ..     .. ","   .....   "],
    "muse":    ["   .....   "," ..     .. "," .  ...  . ",".  .   .  .",
                ". .  R  . .",". .     . .",". .  R  . .",".  .   .  .",
                " .  ...  . "," ..     .. ","   .....   "],
    "download":["     .     ","     .     ","     .     ","     .     ",
                "  .  .  .  ","   . . .   ","    ...    ","     R     ",
                "           ",".         .","..........."],
    "folder":  ["           "," ....      ",".    ..... ",".         .",
                ".         .",".    R    .",".         .",".         .",
                "...........","           ","           "],
    "github":  [" .       . "," ..     .. ","  .......  "," .       . ",
                ".  R   R  .",".         ."," .  ...  . ","  .     .  ",
                "   .. ..   ","    . .    ","    R R    "],
    "bridge":  ["           ","    ...    ","  ..   ..  "," .       . ",
                ".         .",".    R    .","...........",". .     . .",
                ". .     . .",". .     . .","..........."],
    "play":    ["   ....... "," .         ",".   .      ",".   ..     ",
                ".   ... R  ",".   ....   ",".   ...    ",".   ..     ",
                ".   .      "," .         ","   ....... "],
}

def draw_dot_icon(draw, x, y, size, icon):
    pattern = DOT_PATTERNS.get(icon, DOT_PATTERNS["browser"])
    cell = size / 11.0
    for ry, row in enumerate(pattern):
        for rx, ch in enumerate(row):
            if ch == " ":
                continue
            cx, cy = x + (rx + .5) * cell, y + (ry + .5) * cell
            r = max(1.2, cell * .30)
            draw.ellipse((cx-r, cy-r, cx+r, cy+r),
                         fill=RED if ch == "R" else WHITE)


def dashboard():
    img = background(11, (1020,80), 78)
    d = top_bar(img, "THE DOT DASHBOARD")
    draw_text(d, (36,112), "Buenos días", 27, WHITE)
    draw_text(d, (34,140), "09:35", 82, RED, dot=True)
    draw_text(d, (430,126), "Domingo en tu ciudad", 25, WHITE, True)
    draw_text(d, (432,162), "18°  soleado  ·  máx 24°  mín 11°", 20, GRAY)
    draw_text(d, (432,192), "mejor ventana 12:00–17:00 · atardecer 18:42", 17, GRAY)
    # dotted sun
    cx, cy = 1170, 160
    for ring in range(5):
        r = 14 + ring*13
        n = 10 + ring*8
        for i in range(n):
            a = 2*math.pi*i/n
            x, y = cx+math.cos(a)*r, cy+math.sin(a)*r
            d.ellipse((x-3,y-3,x+3,y+3), fill=WHITE)
    d.ellipse((cx-8,cy-8,cx+8,cy+8), fill=RED)
    # left free panel
    rounded(d, (24,238,404,728), 28)
    section_label(d, 50, 264, "Panel libre")
    draw_text(d, (50,292), "Tu proyecto\nva aquí", 38, WHITE, True, spacing=2)
    draw_text(d, (50,382), wrap(d, "Idiomas, metas, hábitos, notas o lo que Muse te ayude a montar.", font(19), 310), 19, GRAY, spacing=7)
    for i, (label, value) in enumerate([("HOY", "frase útil"), ("META", "paso pequeño"), ("RACHA", "día 01")]):
        y = 500 + i*66
        rounded(d, (50,y,378,y+50), 16, (30,30,33,230), (58,58,60,255))
        draw_text(d, (68,y+25), label, 14, RED, True, anchor="lm")
        draw_text(d, (150,y+25), value, 18, WHITE, anchor="lm")
    # music / videos
    for idx, (x, title, sub, glyph) in enumerate([
        (424, "Música", "Tus archivos, con portada", "music"),
        (852, "Videos", "Tu biblioteca local", "play"),
    ]):
        rounded(d, (x,238,x+404,526), 28)
        section_label(d, x+26, 264, title)
        # abstract cover art
        art = (x+26,300,x+378,438)
        rounded(d, art, 20, (38,38,41,255), (70,70,72,255))
        if idx == 0:
            for i in range(18):
                bx = x+58+i*17
                bh = 28 + int(62*abs(math.sin(i*1.7)))
                col = RED if i in (5,11) else WHITE
                d.rounded_rectangle((bx,438-bh,bx+8,438), radius=4, fill=col)
            # simple music note, drawn (font has no ♪ glyph)
            d.ellipse((x+176,356,x+206,380), fill=WHITE)
            d.rectangle((x+198,306,x+206,366), fill=WHITE)
            d.polygon([(x+198,306),(x+232,318),(x+232,340),(x+206,330)], fill=RED)
        else:
            for i in range(7):
                yy = 318+i*17
                d.line((x+48,yy,x+356,yy-28), fill=(120,120,122), width=2)
            d.ellipse((x+168,338,x+236,406), fill=RED)
            draw_play(d, x+203, 372, 17, WHITE)
        draw_text(d, (x+26,456), sub, 19, WHITE, True)
        draw_play(d, x+36, 494, 8, GRAY)
        draw_text(d, (x+54,486), "Reproducir      ↓  Guardar", 16, GRAY)
    # SHORTCUTS PC under music/videos: 3x2 dot-icon buttons that
    # open programs/folders/links on the PC (targets stay on PC).
    rounded(d, (424,546,1256,728), 28)
    section_label(d, 450, 566, "Shortcuts PC")
    draw_text(d, (1230,566), "toca para abrir en tu PC", 15, GRAY, anchor="ra")
    shortcuts=[("Navegador","browser"),("Muse","muse"),("Descargas","download"),
               ("Documentos","folder"),("YouTube","play"),("Carpeta puente","bridge")]
    for i,(label,icon) in enumerate(shortcuts):
        x=450+(i%3)*272; y=596+(i//3)*62
        rounded(d, (x,y,x+256,y+52), 26, (30,30,33,255), (58,58,60,255))
        draw_dot_icon(d, x+16, y+6, 40, icon)
        draw_text(d, (x+66,y+26), label, 18, WHITE, True, anchor="lm")
    dots(d, 0)
    return img

def pine(draw, cx=1015, top=92, bottom=650):
    rnd = random.Random(42)
    rows = 28
    for r in range(rows):
        y = top + r*(bottom-top)/rows
        half = 18 + (r/rows)**1.25*245
        count = max(2, int(half/18))
        for i in range(count+1):
            x = cx-half + (2*half)*(i/count if count else .5)
            # triangular silhouette with a little jitter
            x += rnd.uniform(-2,2); y2 = y+rnd.uniform(-2,2)
            col = RED if rnd.random() < .10 else (232,232,230)
            rad = 5 if r > 4 else 6
            draw.ellipse((x-rad,y2-rad,x+rad,y2+rad), fill=col)
    for r in range(5):
        y = bottom+14+r*18
        for dx in (-18,0,18):
            draw.ellipse((cx+dx-4,y-4,cx+dx+4,y+4), fill=(210,210,208))
    draw.ellipse((cx-10,top-24,cx+10,top-4), fill=RED)

def ambiente():
    img = background(23, (1010,80), 105)
    d = ImageDraw.Draw(img)
    pine(d)
    draw_text(d, (64,214), "Buenos días", 28, WHITE)
    draw_text(d, (60,248), "09:35", 118, RED, dot=True)
    draw_text(d, (68,382), "Domingo · 18° soleado", 24, WHITE)
    draw_text(d, (68,420), "tu ciudad", 21, RED)
    draw_text(d, (64,646), "fa la la latte", 34, WHITE)
    d.ellipse((66,706,80,720), fill=RED)
    draw_text(d, (94,700), "27 · 12 · DOMINGO", 20, GRAY)
    # SONANDO card over pine
    rounded(d, (842,556,1228,704), 26, (10,10,12,224), (92,92,94,255))
    for i, h in enumerate([14,28,20,36,24]):
        x = 870+i*13
        d.rounded_rectangle((x,624-h,x+7,624), radius=3, fill=RED if i==3 else WHITE)
    draw_text(d, (946,584), "SONANDO", 15, RED, True)
    draw_text(d, (946,610), "Canción de ejemplo", 22, WHITE, True)
    draw_text(d, (946,640), "Artista local", 17, GRAY)
    d.rounded_rectangle((870,668,1198,675), radius=4, fill=(70,70,72))
    d.rounded_rectangle((870,668,1046,675), radius=4, fill=RED)
    draw_text(d, (870,682), "1:24", 13, GRAY)
    draw_text(d, (1198,682), "3:48", 13, GRAY, anchor="ra")
    return img

def clima():
    img = background(31, (1080,90), 82)
    d = top_bar(img, "CLIMA LOCAL")
    draw_text(d, (36,118), "Clima", 42, WHITE, True)
    draw_text(d, (38,170), "Directo en la tablet, sin depender del puente.", 19, GRAY)
    rounded(d, (36,224,1244,650), 34, (12,12,14,226), (78,78,80,255))
    # dot grid inside panel
    for x in range(76, 1210, 42):
        for y in range(258, 620, 42):
            d.ellipse((x-2,y-2,x+2,y+2), fill=(58,58,60))
    section_label(d, 76, 262, "Domingo · tu ciudad")
    draw_text(d, (74,298), "sunday mood: do not move", 54, WHITE, True)
    draw_text(d, (76,374), "18°C ahora · soleado · máx 24° · mín 11°", 27, WHITE)
    draw_text(d, (76,420), "mejor ventana 12:00–17:00 · atardecer 18:42", 23, GRAY)
    d.line((76,474,1168,474), fill=RED, width=5)
    draw_text(d, (76,500), "Frase configurable: Muse la adapta a tu día.", 22, RED, True)
    # hourly bars
    vals = [11,13,16,19,22,24,23,20,17]
    for i, v in enumerate(vals):
        x = 92+i*112
        h = int((v-8)*5.2)
        d.rounded_rectangle((x,626-h,x+42,626), radius=8, fill=RED if v==24 else (225,225,222))
        draw_text(d, (x+21,634), f"{8+i:02d}", 13, GRAY, anchor="ma")
    # dotted sun
    cx, cy = 1132, 330
    for ring in range(4):
        r=16+ring*15; n=10+ring*8
        for i in range(n):
            a=2*math.pi*i/n; x=cx+math.cos(a)*r; y=cy+math.sin(a)*r
            d.ellipse((x-3,y-3,x+3,y+3), fill=WHITE)
    d.ellipse((cx-8,cy-8,cx+8,cy+8), fill=RED)
    rounded(d, (36,676,1244,728), 24, (20,20,22,220), LINE)
    draw_text(d, (64,702), "Configura ciudad, frase y unidades desde el chat con Muse.", 19, GRAY, anchor="lm")
    dots(d, 0)
    return img

def poster(draw, box, title, kind, accent=RED):
    x0,y0,x1,y1 = box
    # clip-ish rounded poster
    rounded(draw, box, 18, (34,34,37,255), (82,82,84,255))
    # original abstract art
    if kind == 0:  # orbit
        draw.ellipse((x0+38,y0+28,x1-38,y0+150), outline=WHITE, width=4)
        draw.ellipse((x0+78,y0+62,x1-78,y0+118), fill=accent)
        draw.line((x0+18,y0+148,x1-18,y0+42), fill=WHITE, width=3)
    elif kind == 1:  # coffee moon
        draw.ellipse((x0+52,y0+24,x1-52,y0+132), fill=WHITE)
        draw.ellipse((x0+82,y0+20,x1-30,y0+128), fill=(34,34,37))
        draw.arc((x0+42,y0+112,x1-42,y0+178), 15, 165, fill=accent, width=7)
    elif kind == 2:  # coast waves
        for i in range(6):
            yy=y0+42+i*22
            pts=[(x0+16+j*18, yy+int(10*math.sin(j*1.2+i))) for j in range(10)]
            draw.line(pts, fill=accent if i==3 else WHITE, width=4)
    elif kind == 3:  # lighthouse
        draw.polygon([(x0+82,y0+150),(x0+104,y0+44),(x0+126,y0+150)], fill=WHITE)
        draw.polygon([(x0+104,y0+58),(x1-66,y0+30),(x1-66,y0+86)], fill=(255,30,30,150))
        draw.rectangle((x0+88,y0+86,x0+120,y0+104), fill=accent)
    elif kind == 4:  # paper city
        for i,h in enumerate([72,116,88,132,64]):
            bx=x0+22+i*34
            draw.rectangle((bx,y0+154-h,bx+26,y0+154), outline=WHITE, width=3)
            draw.ellipse((bx+8,y0+142-h,bx+18,y0+152-h), fill=accent)
    elif kind == 5:  # planet
        draw.ellipse((x0+48,y0+30,x1-48,y0+142), fill=(210,210,208))
        draw.ellipse((x0+76,y0+58,x0+104,y0+86), fill=(90,90,92))
        draw.arc((x0+14,y0+76,x1-14,y0+150), 190, 350, fill=accent, width=7)
    elif kind == 6:  # river house
        draw.polygon([(x0+42,y0+92),(x0+104,y0+42),(x1-42,y0+92)], fill=WHITE)
        draw.rectangle((x0+62,y0+92,x1-62,y0+142), outline=WHITE, width=4)
        for i in range(3):
            yy=y0+154+i*14
            draw.line((x0+24,yy,x1-24,yy+8), fill=accent if i==1 else GRAY, width=3)
    elif kind == 8:  # endless sunday horizon
        draw.ellipse((x0+62,y0+34,x1-62,y0+158), fill=accent)
        for i in range(4):
            yy=y0+132+i*16
            draw.rectangle((x0+18,yy,x1-18,yy+6), fill=(34,34,37))
        draw.line((x0+18,y0+188,x1-18,y0+188), fill=WHITE, width=4)
    else:  # signal
        cx=(x0+x1)//2; cy=y0+92
        for r in (22,46,70):
            draw.arc((cx-r,cy-r,cx+r,cy+r), 215, 325, fill=WHITE, width=5)
        draw.ellipse((cx-9,cy-9,cx+9,cy+9), fill=accent)
    # title block
    draw.rectangle((x0+1,y1-72,x1-1,y1-1), fill=(10,10,12,232))
    wrapped = wrap(draw, title.upper(), font(17, True), x1-x0-28)
    draw_text(draw, (x0+14,y1-62), wrapped, 17, WHITE, True, spacing=1)
    # play/download
    draw.ellipse((x1-58,y0+14,x1-16,y0+56), fill=RED)
    draw_play(draw, x1-37, y0+35, 10, WHITE)
    draw.ellipse((x1-58,y0+64,x1-16,y0+106), fill=(12,12,14,225), outline=(110,110,112))
    draw_text(draw, (x1-37,y0+85), "↓", 20, WHITE, True, anchor="mm")

def peliculas():
    img = background(41, (1120,70), 66)
    d = top_bar(img, "PELÍCULAS")
    draw_text(d, (36,112), "Películas", 40, WHITE, True)
    draw_text(d, (310,128), "tu biblioteca local · archivos tuyos", 19, GRAY)
    pill(d, (1036,116,1244,158), "+ Añadir", RED, WHITE, RED, 16)
    section_label(d, 36, 178, "Seguir viendo")
    titles1 = ["La última órbita", "Café a medianoche", "Neón en la costa", "El faro dormido"]
    for i, title in enumerate(titles1):
        x = 36+i*312
        poster(d, (x,208,x+284,478), title, i)
        # progress
        d.rounded_rectangle((x+14,452,x+270,458), radius=3, fill=(72,72,74))
        d.rounded_rectangle((x+14,452,x+14+int(256*(.28+.16*i)),458), radius=3, fill=RED)
    section_label(d, 36, 502, "Tu biblioteca")
    titles2 = ["Ciudad de papel", "Marte en domingo", "La casa del río", "Señal perdida", "Domingo eterno"]
    for i, title in enumerate(titles2):
        x = 36+i*246
        poster(d, (x,532,x+222,724), title, i+4)
    draw_text(d, (36,740), "Posters ficticios de ejemplo", 15, DIM)
    dots(d, 1)
    return img

def retro():
    img = background(53, (1020,70), 70)
    d = top_bar(img, "RETRO TV")
    # TV shell
    rounded(d, (36,116,884,720), 42, (174,174,178,255), (225,225,228,255), 2)
    rounded(d, (66,146,854,612), 34, (12,12,14,255), (52,52,54,255), 3)
    # screen original cartoon scene
    screen = Image.new("RGBA", (752,430), (24,42,72,255))
    sd = ImageDraw.Draw(screen)
    for y in range(430):
        t=y/430
        col=(int(22+54*t), int(48+44*t), int(86+30*t),255) if y<300 else (int(34+30*t),int(58+20*t),int(62+10*t),255)
        sd.line((0,y,752,y), fill=col)
    # sun, palms, ramp, generic skater silhouette
    sd.ellipse((286,58,466,238), fill=(255,196,64,255))
    for yy in range(168,238,18):
        sd.rectangle((286,yy,466,yy+7), fill=(36,62,92,255))
    sd.polygon([(0,430),(210,238),(430,430)], fill=(18,28,48,255))
    sd.polygon([(330,430),(560,252),(752,430)], fill=(14,24,42,255))
    sd.polygon([(70,430),(250,330),(520,330),(700,430)], fill=(42,48,58,255))
    sd.arc((150,300,620,500), 180, 360, fill=(230,230,228), width=8)
    for x in (92,650):
        sd.line((x,330,x+18,218), fill=(10,18,28), width=12)
        for a in range(6):
            ang=math.radians(190+a*28)
            sd.line((x+18,218,x+18+math.cos(ang)*82,218+math.sin(ang)*48), fill=(10,18,28), width=8)
    # generic skater, original shapes only
    sd.ellipse((338,196,376,234), fill=(232,184,140,255))  # head
    sd.pieslice((332,188,382,228), 180, 360, fill=RED)      # cap
    sd.line((358,232,330,282), fill=RED, width=24)          # shirt
    sd.line((348,248,298,224), fill=(232,184,140), width=13) # arms
    sd.line((350,254,404,276), fill=(232,184,140), width=13)
    sd.line((330,282,296,326), fill=(22,28,48), width=17)   # legs
    sd.line((330,282,382,318), fill=(22,28,48), width=17)
    sd.line((268,338,414,324), fill=(245,245,242), width=11) # board
    sd.line((268,338,414,324), fill=RED, width=4)
    sd.ellipse((300,338,316,354), fill=WHITE); sd.ellipse((382,326,398,342), fill=WHITE)
    # scanlines
    for y in range(0,430,4):
        sd.line((0,y,752,y), fill=(0,0,0,72), width=1)
    # OSD
    sd.rounded_rectangle((22,20,168,76), radius=12, fill=(0,0,0,205))
    draw_text(sd, (42,48), "CH 02", 34, WHITE, dot=True, anchor="lm")
    draw_text(sd, (724,44), "02:57", 28, WHITE, dot=True, anchor="rm")
    sd.rounded_rectangle((22,356,730,410), radius=16, fill=(0,0,0,190))
    draw_text(sd, (44,383), "›  Ahora: tu canal · T1 E1", 20, WHITE, anchor="lm")
    draw_text(sd, (706,383), "VOL ||||–", 17, GRAY, anchor="rm")
    # rounded mask
    mask = Image.new("L", screen.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0,0,752,430), radius=26, fill=255)
    img.paste(screen, (84,164), mask)
    d = ImageDraw.Draw(img)
    # speakers + controls
    for base_x in (96,650):
        for r in range(4):
            for c in range(12):
                x=base_x+c*15; y=640+r*14
                d.ellipse((x-3,y-3,x+3,y+3), fill=(70,70,74))
    draw_text(d, (460,638), "RETRO TV", 22, (52,52,56), True, anchor="ma")
    draw_text(d, (460,664), "CRT STYLE", 11, (92,92,96), anchor="ma")
    labels=["POWER","CH -","CH +","VOL -","VOL +","MENU"]
    for i,label in enumerate(labels):
        x=250+i*76
        pill(d, (x,686,x+66,714), label, (28,28,31,255), WHITE, (28,28,31,255), 10)
    d.ellipse((226,694,240,708), fill=RED)
    # guide
    rounded(d, (908,116,1244,720), 30, (14,14,16,232), LINE)
    draw_text(d, (936,142), "RETRO TV", 34, RED, dot=True)
    draw_text(d, (938,188), "Guía de canales", 17, GRAY)
    channels=[("CH 02","Rocket Power",True),("CH 03","Hey Arnold!",False),("CH 04","Tu serie",False),("CH 05","Caricaturas",False),("CH 06","Series retro",False)]
    for i,(ch,name,active) in enumerate(channels):
        y=226+i*76
        rounded(d, (936,y,1216,y+60), 18, RED if active else (28,28,31,255), RED if active else (62,62,64,255))
        draw_text(d, (958,y+30), ch, 22, WHITE, dot=True, anchor="lm")
        draw_text(d, (1048,y+30), name, 17, WHITE, True, anchor="lm")
        if active:
            draw_text(d, (1196,y+30), "›", 26, WHITE, True, anchor="mm")
    draw_text(d, (938,626), "Una carpeta por canal.", 16, GRAY)
    draw_text(d, (938,652), "Tus capítulos, tu programación.", 16, GRAY)
    dots(d, 2)
    return img

def avisos():
    img = background(67, (1060,80), 72)
    d = top_bar(img, "AVISOS")
    draw_text(d, (36,112), "Avisos", 42, WHITE, True)
    draw_text(d, (238,130), "recordatorios simples, sin ruido", 19, GRAY)
    pill(d, (1036,116,1244,158), "+ Nuevo aviso", RED, WHITE, RED, 16)
    items=[
        ("09:00", "Revisar el día", "Tres prioridades y café."),
        ("11:00", "Reto de hoy", "Cinco minutos, sin acumular tarea."),
        ("13:30", "Pausa y agua", "Levántate, respira, vuelve."),
        ("18:45", "Cerrar pendientes", "Deja mañana listo en una nota."),
        ("21:30", "Modo ambiente", "Pantalla tranquila para terminar el día."),
    ]
    for i,(time,title,sub) in enumerate(items):
        y=188+i*104
        rounded(d, (36,y,1244,y+86), 24, (18,18,20,224), LINE)
        draw_text(d, (70,y+43), time, 34, RED, dot=True, anchor="lm")
        d.line((214,y+18,214,y+68), fill=(70,70,72), width=2)
        draw_text(d, (244,y+22), title, 25, WHITE, True)
        draw_text(d, (244,y+54), sub, 17, GRAY)
        pill(d, (1084,y+24,1208,y+62), "listo" if i<2 else "pendiente", (30,30,33,255), GRAY, (62,62,64,255), 14, False)
    dots(d, 3)
    return img

def contact_sheet(images):
    thumb_w, thumb_h = 640, 400
    sheet = Image.new("RGB", (thumb_w*3, (thumb_h+54)*2), (10,10,11))
    d = ImageDraw.Draw(sheet)
    labels=["dashboard.png","ambiente.png","clima.png","peliculas.png","retro-tv.png","avisos.png"]
    for i,(img,label) in enumerate(zip(images,labels)):
        x=(i%3)*thumb_w; y=(i//3)*(thumb_h+54)
        sheet.paste(img.convert("RGB").resize((thumb_w,thumb_h), Image.LANCZOS), (x,y))
        d.rectangle((x,y+thumb_h,x+thumb_w,y+thumb_h+54), fill=(14,14,16))
        draw_text(d, (x+20,y+thumb_h+27), label, 20, WHITE, True, anchor="lm")
        d.ellipse((x+thumb_w-42,y+thumb_h+20,x+thumb_w-28,y+thumb_h+34), fill=RED)
    return sheet

def main():
    ROOT.mkdir(parents=True, exist_ok=True)
    makers=[("dashboard.png",dashboard),("ambiente.png",ambiente),("clima.png",clima),
            ("peliculas.png",peliculas),("retro-tv.png",retro),("avisos.png",avisos)]
    images=[]
    for name, maker in makers:
        img=maker().convert("RGB")
        assert img.size==(W,H), (name,img.size)
        img.save(ROOT/name, optimize=True)
        images.append(img)
        print(name, img.size, (ROOT/name).stat().st_size)
    sheet=contact_sheet(images)
    sheet.save(ROOT/"contact-sheet.png", optimize=True)
    print("contact-sheet.png", sheet.size, (ROOT/"contact-sheet.png").stat().st_size)

if __name__ == "__main__":
    main()
