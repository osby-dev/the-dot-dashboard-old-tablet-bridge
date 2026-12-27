"""Retro TV para el puente de la tablet: un canal por serie, programacion continua.
La PC es la estacion; la tablet solo sintoniza. Al cambiar de canal entras en el
capitulo y minuto que tocaria estar al aire (como TV de verdad), no desde cero.
Uso desde bridge.py:  from retro_tv import guia
Carpetas: retro-tv/<canal>/*.mp4|*.mkv  (orden alfabetico = orden al aire)
"""
import json, os, shutil, subprocess, time

HERE = os.path.dirname(os.path.abspath(__file__))
RAIZ = os.path.join(HERE, "retro-tv")
EXTS = (".mp4", ".mkv", ".avi", ".mov", ".webm")
DURACION_DEFECTO = 22 * 60  # si ffprobe no esta, bloque clasico de caricatura
CANALES_DEFECTO = [  # (numero, carpeta, nombre en guia)
    (2, "canal-02", "Canal 02"),
    (3, "canal-03", "Canal 03"),
    (4, "canal-04", "Canal 04"),
]

def _canales():
    """Canales desde config.json (retro_channels) o los de ejemplo."""
    try:
        with open(os.path.join(HERE, "config.json"), encoding="utf-8") as f:
            cfg = json.load(f).get("retro_channels")
    except (OSError, ValueError, AttributeError):
        cfg = None
    if isinstance(cfg, list) and cfg:
        canales = []
        for i, item in enumerate(cfg):
            if not isinstance(item, dict):
                continue
            carpeta = str(item.get("folder", "")).strip()
            if not carpeta or "/" in carpeta or "\\" in carpeta:
                continue
            canales.append((int(item.get("number", i + 2)), carpeta,
                            str(item.get("name", carpeta)).strip() or carpeta))
        if canales:
            return canales
    return list(CANALES_DEFECTO)

CANALES = _canales()
_cache = {}

def _ffprobe():
    # ffprobe en PATH o junto a este archivo (ffmpeg.exe de winget
    # a veces no queda en PATH para procesos ya abiertos).
    for nombre in ("ffprobe", "ffprobe.exe"):
        ruta = shutil.which(nombre)
        if ruta:
            return ruta
        local = os.path.join(HERE, nombre)
        if os.path.isfile(local):
            return local
    return None

def _duracion(ruta):
    try:
        st = os.stat(ruta)
        clave = (ruta, st.st_mtime, st.st_size)
    except OSError:
        clave = (ruta, 0, 0)
    if clave in _cache:
        return _cache[clave]
    dur = DURACION_DEFECTO
    probe = _ffprobe()
    if probe:
        try:
            out = subprocess.run(
                [probe, "-v", "error", "-show_entries", "format=duration",
                 "-of", "csv=p=0", ruta],
                capture_output=True, text=True, timeout=10)
            dur = max(1, int(float(out.stdout.strip())))
        except Exception:
            pass
    _cache[clave] = dur
    return dur

def _capitulos(carpeta):
    d = os.path.join(RAIZ, carpeta)
    if not os.path.isdir(d):
        return []
    return sorted((f for f in os.listdir(d)
                   if f.lower().endswith(EXTS)
                   and os.path.isfile(os.path.join(d, f))),
                  key=str.lower)

def ahora_en_canal(carpeta, t=None):
    """Capitulo al aire y segundo dentro de el, en programacion continua.
    Ancla: medianoche local; el ciclo se repite con la suma de duraciones."""
    caps = _capitulos(carpeta)
    if not caps:
        return None
    durs = [_duracion(os.path.join(RAIZ, carpeta, c)) for c in caps]
    t = time.time() if t is None else t
    lt = time.localtime(t)
    desde_medianoche = lt.tm_hour * 3600 + lt.tm_min * 60 + lt.tm_sec
    pos = desde_medianoche % sum(durs)
    for cap, dur in zip(caps, durs):
        if pos < dur:
            return {"archivo": cap, "segundo": pos, "duracion": dur,
                    "restan": dur - pos}
        pos -= dur
    return {"archivo": caps[0], "segundo": 0, "duracion": durs[0],
            "restan": durs[0]}

def guia(t=None):
    """Guia lista para la tablet: solo texto, sin logos (ligera, sin reinicios)."""
    salida = []
    for num, carpeta, nombre in CANALES:
        al_aire = ahora_en_canal(carpeta, t)
        caps = _capitulos(carpeta)
        siguiente = None
        if al_aire and caps:
            i = caps.index(al_aire["archivo"])
            siguiente = caps[(i + 1) % len(caps)]
        salida.append({"canal": num, "nombre": nombre, "carpeta": carpeta,
                       "capitulos": len(caps), "al_aire": al_aire,
                       "siguiente": siguiente})
    return salida

if __name__ == "__main__":
    print(json.dumps(guia(), ensure_ascii=False, indent=2))
