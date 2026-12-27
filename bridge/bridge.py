#!/usr/bin/env python3
"""Puente The Dot Dashboard | old tablet bridge | MUSE PROJECT (solo librería estándar).

Corre en tu PC (Windows/Mac/Linux): doble clic o `python3 bridge.py`.
Imprime la dirección para la tablet y el token para Config.
- Responde al instante lo local (hora, fecha, hola).
- Lo demás va a cola_muse.jsonl; Muse lo lee de esta carpeta y deja
  su respuesta en respuestas/<id>.txt; la tablet la recoge sola.
- Personalización: config.json (desde config.example.json) y
  panel-left.txt junto a este archivo. Shortcuts PC: botones en la
  tablet que abren programas, carpetas o links en esta PC; los
  targets viven solo en config.json y la tablet solo manda el id.
- Media propia: peliculas/, musica/, videos/, wallpapers/ y
  retro-tv/<canal>/ con tus archivos. Nada se descarga de internet.
"""
import glob
import json
import os
import re
import secrets
import socket
import sys
import webbrowser
import threading
import time
import urllib.error
import urllib.request
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

HERE = os.path.dirname(os.path.abspath(__file__))
QUEUE = os.path.join(HERE, "cola_muse.jsonl")
ANSWERS = os.path.join(HERE, "respuestas")
AUDIOS = os.path.join(HERE, "audios")
VIDEOS = os.path.join(HERE, "videos")
MUSICA = os.path.join(HERE, "musica")
WALLPAPERS = os.path.join(HERE, "wallpapers")
PELICULAS = os.path.join(HERE, "peliculas")
CONFIG_FILE = os.path.join(HERE, "config.json")
PANEL_FILES = {"left": os.path.join(HERE, "panel-left.txt")}
AVISOS_FILE = os.path.join(HERE, "avisos.txt")
VERSION_FILE = os.path.join(HERE, "version.txt")
TOKEN_FILE = os.path.join(HERE, "token.txt")
PORT = 8765
VIDEO_EXTS = (".mp4", ".m4v")
PELICULA_EXTS = (".mp4", ".m4v", ".mkv")  # biblioteca (v8.4): suma mkv
AUDIO_EXTS = (".mp3", ".m4a")
IMAGE_EXTS = (".jpg", ".jpeg", ".png")
COVER_EXTS = (".jpg", ".png")  # portada de música (v8.3): solo jpg/png
def get_token():
    if os.path.exists(TOKEN_FILE):
        with open(TOKEN_FILE, encoding="utf-8") as f:
            t = f.read().strip()
            if t:
                return t
    t = secrets.token_hex(3)  # 6 caracteres, fácil de teclear en la tablet
    with open(TOKEN_FILE, "w", encoding="utf-8") as f:
        f.write(t)
    return t


TOKEN = get_token()


def load_config():
    """config.json de la persona; sin archivo, defaults genéricos."""
    try:
        with open(CONFIG_FILE, encoding="utf-8") as f:
            data = json.load(f)
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError):
        return {}


def get_panel(which):
    """Panel libre desde panel-*.txt. Primera línea «# Título»."""
    path = PANEL_FILES.get(which)
    if not path:
        return {"title": "", "text": ""}
    try:
        with open(path, encoding="utf-8") as f:
            lines = f.read().splitlines()
    except OSError:
        return {"title": "", "text": ""}
    title = ""
    if lines and lines[0].strip().startswith("#"):
        title = lines[0].strip().lstrip("#").strip()
        lines = lines[1:]
    return {"title": title, "text": "\n".join(lines).strip()}


# ---------- Shortcuts PC ----------
# Botones en Principal que abren cosas en esta PC. La lista blanca
# vive en config.json ("shortcuts": id/label/icon/type/target) y el
# target nunca sale del puente: GET /shortcuts solo manda
# id/label/icon y POST /shortcut solo recibe el id. Tipos seguros:
# "url" (http/https), "folder" (carpeta/archivo local) y "app"
# (programa instalado; "@browser" = navegador del sistema,
# "@muse-app" = app Muse instalada, con caída a la web).
# Sin shell arbitrario: subprocess con lista de argumentos.
DEFAULT_SHORTCUTS = [
    {"id": "navegador", "label": "Navegador", "icon": "browser",
     "type": "app", "target": "@browser"},
    {"id": "muse", "label": "Muse", "icon": "muse",
     "type": "app", "target": "@muse-app"},
    {"id": "descargas", "label": "Descargas", "icon": "download",
     "type": "folder", "target": "~/Downloads"},
    {"id": "documentos", "label": "Documentos", "icon": "folder",
     "type": "folder", "target": "~/Documents"},
    {"id": "youtube", "label": "YouTube", "icon": "play",
     "type": "url", "target": "https://youtube.com"},
    {"id": "carpeta-puente", "label": "Carpeta puente", "icon": "bridge",
     "type": "folder", "target": "@bridge"},
]
_SHORTCUT_ID = re.compile(r"^[a-z0-9][a-z0-9_-]{0,39}$")
_SHORTCUT_ICONS = {"browser", "muse", "download", "folder",
                   "github", "play", "bridge", "app"}


def get_shortcuts():
    """Lista blanca validada desde config.json (máx. 6, rejilla 3x2).

    Sin campo "shortcuts" (o si no es lista) usa los defaults
    genéricos. Una lista vacía se respeta: sin botones.
    """
    cfg = load_config()
    raw = cfg.get("shortcuts", None)
    if not isinstance(raw, list):
        raw = DEFAULT_SHORTCUTS
    salida = []
    vistos = set()
    for item in raw:
        if not isinstance(item, dict) or len(salida) >= 6:
            continue
        sid = str(item.get("id", "")).strip().lower()
        label = str(item.get("label", "")).strip()
        icon = str(item.get("icon", "app")).strip().lower()
        tipo = str(item.get("type", "")).strip().lower()
        target = str(item.get("target", "")).strip()
        if (not _SHORTCUT_ID.match(sid) or sid in vistos or not label
                or tipo not in ("url", "folder", "app") or not target):
            continue
        if icon not in _SHORTCUT_ICONS:
            icon = "app"
        vistos.add(sid)
        salida.append({"id": sid, "label": label[:28], "icon": icon,
                       "type": tipo, "target": target})
    return salida


def public_shortcuts():
    """Lo único que ve la tablet: id, label e icon. Sin targets."""
    return [{"id": s["id"], "label": s["label"], "icon": s["icon"]}
            for s in get_shortcuts()]


def public_config():
    """config.json sin los targets de shortcuts (quedan en la PC)."""
    cfg = dict(load_config())
    cfg.pop("shortcuts", None)
    return cfg


def _expand_target(target):
    if target == "@bridge":
        return HERE
    return os.path.expanduser(os.path.expandvars(target))


def _launch_path(path):
    """Abre carpeta/archivo con el manejador del sistema, sin shell."""
    if sys.platform.startswith("win"):
        os.startfile(path)  # noqa: S606 - ruta de la lista blanca
    elif sys.platform == "darwin":
        subprocess.Popen(["open", path])
    else:
        subprocess.Popen(["xdg-open", path])


def _launch_url(url):
    if not (url.startswith("http://") or url.startswith("https://")):
        raise ValueError("solo links http/https")
    if sys.platform.startswith("win") or sys.platform == "darwin" \
            or shutil.which("xdg-open"):
        _launch_path(url)
    elif not webbrowser.open(url):
        raise LookupError("no encontré un navegador para abrir el link")


def _browser_candidates():
    home = os.path.expanduser("~")
    if sys.platform.startswith("win"):
        bases = [os.environ.get("ProgramFiles", ""),
                 os.environ.get("ProgramFiles(x86)", ""),
                 os.path.join(home, "AppData", "Local")]
        rels = [r"Google\Chrome\Application\chrome.exe",
                r"Microsoft\Edge\Application\msedge.exe",
                r"Mozilla Firefox\firefox.exe"]
        return [os.path.join(b, r) for b in bases if b for r in rels]
    if sys.platform == "darwin":
        return ["/Applications/Google Chrome.app",
                "/Applications/Safari.app",
                "/Applications/Firefox.app"]
    return [shutil.which(n) or "" for n in
            ("google-chrome", "chromium", "chromium-browser",
             "firefox", "xdg-open")]



def _find_muse_windows():
    """App Muse de Windows: ("lnk", ruta) / ("aumid", id) / None.

    Es un paquete MSIX (Facebook.Muse) normalmente sin acceso
    directo: el AUMID se deriva de su carpeta en WindowsApps.
    """
    starts = [
        os.path.join(os.environ.get("APPDATA", ""), "Microsoft",
                     "Windows", "Start Menu", "Programs"),
        os.path.join(os.environ.get("ProgramData", r"C:\ProgramData"),
                     "Microsoft", "Windows", "Start Menu", "Programs"),
        os.path.join(os.path.expanduser("~"), "Desktop"),
    ]
    for root in starts:
        if root and os.path.isdir(root):
            for lnk in glob.glob(os.path.join(root, "**", "Muse.lnk"),
                                 recursive=True):
                return ("lnk", lnk)
    wa = os.path.join(os.environ.get("ProgramFiles", r"C:\Program Files"),
                      "WindowsApps")
    pkgs = []
    for d in glob.glob(os.path.join(wa, "Facebook.Muse_*__*")):
        if not os.path.isdir(d):
            continue
        identity, _, publisher = os.path.basename(d).rpartition("__")
        identity = identity.split("_")[0]
        if identity != "Facebook.Muse" or not publisher:
            continue
        try:
            with open(os.path.join(d, "AppxManifest.xml"),
                      encoding="utf-8", errors="ignore") as f:
                if 'Id="App"' not in f.read(20000):
                    continue
        except OSError:
            pass
        try:
            mtime = os.path.getmtime(d)
        except OSError:
            mtime = 0
        pkgs.append((mtime, f"{identity}_{publisher}!App"))
    if pkgs:
        pkgs.sort(reverse=True)
        return ("aumid", pkgs[0][1])
    return None


def _launch_muse_app():
    """@muse-app: abre la app Muse instalada; si no está, la web."""
    if sys.platform.startswith("win"):
        found = _find_muse_windows()
        if found:
            kind, value = found
            if kind == "lnk":
                os.startfile(value)  # noqa: S606
            else:
                subprocess.Popen(
                    ["explorer.exe", "shell:AppsFolder\\" + value])
            return
    elif sys.platform == "darwin":
        if os.path.isdir("/Applications/Muse.app"):
            subprocess.Popen(["open", "-a", "Muse"])
            return
    else:
        exe = shutil.which("muse")
        if exe:
            subprocess.Popen([exe])
            return
    _launch_url("https://muse.ai")

def _launch_app(target):
    r"""Abre un programa instalado. "@browser" = navegador del sistema,
    "@muse-app" = app Muse (web si no está instalada). También acepta
    un AUMID propio de Windows: "shell:AppsFolder\\<id>"."""
    if target == "@muse-app":
        _launch_muse_app()
        return
    if target.startswith("shell:AppsFolder\\"):
        aumid = target[len("shell:AppsFolder\\"):]
        if not sys.platform.startswith("win") or not re.match(
                r"^[A-Za-z0-9._-]+![A-Za-z0-9._-]+$", aumid):
            raise ValueError("AUMID no válido: " + aumid[:60])
        subprocess.Popen(["explorer.exe", target])
        return
    if target == "@browser":
        for cand in _browser_candidates():
            if cand and os.path.exists(cand):
                if sys.platform == "darwin":
                    subprocess.Popen(["open", "-a", cand])
                elif sys.platform.startswith("win"):
                    os.startfile(cand)  # noqa: S606
                else:
                    subprocess.Popen([cand])
                return
        if webbrowser.open("about:blank"):
            return
        raise LookupError("no encontré un navegador en esta PC")
    path = _expand_target(target)
    if os.path.exists(path):
        if sys.platform == "darwin" and path.endswith(".app"):
            subprocess.Popen(["open", "-a", path])
        elif sys.platform.startswith("win"):
            os.startfile(path)  # noqa: S606
        else:
            subprocess.Popen([path])
        return
    exe = shutil.which(target)
    if exe:
        subprocess.Popen([exe])
        return
    if sys.platform == "darwin":
        # Nombre de app instalada, ej. "Google Chrome".
        subprocess.Popen(["open", "-a", target])
        return
    raise LookupError("no encontré ese programa en esta PC")


def open_shortcut(sid):
    """Abre el shortcut de la lista blanca. ValueError si el id no
    existe; LookupError si el target no está en esta PC."""
    for s in get_shortcuts():
        if s["id"] == sid:
            if s["type"] == "url":
                _launch_url(s["target"])
            elif s["type"] == "folder":
                path = _expand_target(s["target"])
                if not os.path.exists(path):
                    raise LookupError(
                        "esa carpeta no existe en esta PC: " + s["label"])
                _launch_path(path)
            else:
                _launch_app(s["target"])
            return s
    raise ValueError("shortcut no configurado: " + str(sid)[:40])


def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


def local_answer(text):
    s = text.lower()
    now = datetime.now()
    if "hora" in s:
        return now.strftime("Son las %H:%M.")
    if "fecha" in s or "qué día" in s or "que dia" in s:
        return now.strftime("Hoy es %d/%m/%Y.")
    if "hola" in s:
        return "Hola. Puente conectado, ya te oigo desde la tablet."
    return None


def get_avisos():
    """Avisos y recordatorios desde avisos.txt, uno por línea.

    Formato «HH:MM | texto» (la hora es opcional: sin «|», toda la
    línea es texto). Líneas vacías y comentarios con # se ignoran.
    Sin archivo: lista vacía, la app muestra su estado vacío.
    """
    avisos = []
    try:
        with open(AVISOS_FILE, encoding="utf-8") as f:
            lines = f.readlines()
    except OSError:
        return avisos
    for line in lines:
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        hora, sep, texto = line.partition("|")
        if sep:
            hora, texto = hora.strip(), texto.strip()
        else:
            hora, texto = "", line
        if texto:
            avisos.append({"hora": hora, "texto": texto})
    return avisos


# ---------- Retro TV (v9.4): un canal por serie ----------
# La PC es la estación; la tablet solo sintoniza. Carpetas
# retro-tv/<canal>/ con los capítulos que ponga la persona; la guía y la
# programación continua (anclada a medianoche) salen de retro_tv.py
# junto al puente. Si el módulo falta, se usa una guía equivalente
# mínima y el puente no se cae. Video: directo solo si es MP4
# H.264/AAC ≤854x480 y ≤~1.5 Mbps; si no, se preconvierte/cachea en
# retro-tv-cache/ a 480p H.264/AAC con faststart, para que la tablet
# pueda reproducir y buscar al segundo «al aire» con Range (una
# transcodificación en vivo por pipe no permitiría ese seek).
import hashlib
import shutil
import subprocess

RETRO_DIR = os.path.join(HERE, "retro-tv")
RETRO_CACHE = os.path.join(HERE, "retro-tv-cache")
RETRO_EXTS = (".mp4", ".m4v", ".mkv", ".avi", ".mov", ".webm")
RETRO_CANALES_FALLBACK = [
    (2, "canal-02", "Canal 02"),
    (3, "canal-03", "Canal 03"),
    (4, "canal-04", "Canal 04"),
]
try:
    import retro_tv as _retro_tv
except Exception:
    _retro_tv = None

_probe_cache = {}
_transcode_state = {}
_transcode_lock = threading.Lock()


def _retro_canales():
    cfg = load_config().get("retro_channels")
    if isinstance(cfg, list) and cfg:
        canales = []
        for i, item in enumerate(cfg):
            if not isinstance(item, dict):
                continue
            carpeta = str(item.get("folder", "")).strip()
            if not carpeta or "/" in carpeta or "\\" in carpeta:
                continue
            canales.append((int(item.get("number", i + 2)), carpeta,
                            str(item.get("name", carpeta)).strip()
                            or carpeta))
        if canales:
            return canales
    if _retro_tv is not None:
        try:
            return list(_retro_tv.CANALES)
        except Exception:
            pass
    return list(RETRO_CANALES_FALLBACK)


def _retro_capitulos(carpeta):
    d = os.path.join(RETRO_DIR, carpeta)
    if not os.path.isdir(d):
        return []
    return sorted((f for f in os.listdir(d)
                   if f.lower().endswith(RETRO_EXTS)
                   and os.path.isfile(os.path.join(d, f))),
                  key=str.lower)


def retro_guia():
    if _retro_tv is not None:
        try:
            return _retro_tv.guia()
        except Exception:
            pass
    # Respaldo sin módulo: misma semántica, duración clásica 22 min.
    salida = []
    lt = time.localtime()
    desde = lt.tm_hour * 3600 + lt.tm_min * 60 + lt.tm_sec
    for num, carpeta, nombre in _retro_canales():
        caps = _retro_capitulos(carpeta)
        al_aire = None
        siguiente = None
        if caps:
            dur = 22 * 60
            pos = desde % (dur * len(caps))
            i = pos // dur
            al_aire = {"archivo": caps[i], "segundo": pos % dur,
                       "duracion": dur, "restan": dur - (pos % dur)}
            siguiente = caps[(i + 1) % len(caps)]
        salida.append({"canal": num, "nombre": nombre, "carpeta": carpeta,
                       "capitulos": len(caps), "al_aire": al_aire,
                       "siguiente": siguiente})
    return salida


def _herramienta(nombre):
    for candidato in (nombre, nombre + ".exe"):
        ruta = shutil.which(candidato)
        if ruta:
            return ruta
        local = os.path.join(HERE, candidato)
        if os.path.isfile(local):
            return local
    return None


def _ffmpeg():
    return _herramienta("ffmpeg")


def _ffprobe():
    return _herramienta("ffprobe")


def _probe(path):
    try:
        st = os.stat(path)
        clave = (path, st.st_mtime, st.st_size)
    except OSError:
        return None
    if clave in _probe_cache:
        return _probe_cache[clave]
    info = None
    probe = _ffprobe()
    if probe:
        try:
            out = subprocess.run(
                [probe, "-v", "error", "-show_streams", "-show_format",
                 "-of", "json", path],
                capture_output=True, text=True, timeout=15)
            data = json.loads(out.stdout or "{}")
            video = None
            audio = None
            for stream in data.get("streams", []):
                if stream.get("codec_type") == "video" and video is None:
                    video = stream
                elif stream.get("codec_type") == "audio" and audio is None:
                    audio = stream
            fmt = data.get("format", {})
            dur = float(fmt.get("duration") or 0)
            bitrate = int(fmt.get("bit_rate") or 0)
            if not bitrate and dur > 0:
                bitrate = int(st.st_size * 8 / dur)
            if video:
                info = {
                    "vcodec": video.get("codec_name", ""),
                    "acodec": audio.get("codec_name", "") if audio else "",
                    "width": int(video.get("width") or 0),
                    "height": int(video.get("height") or 0),
                    "bitrate": bitrate,
                    "duracion": dur,
                }
        except Exception:
            info = None
    _probe_cache[clave] = info
    return info


def _retro_apto(path):
    """True si la tablet lo puede reproducir directo sin convertir."""
    if os.path.splitext(path)[1].lower() not in (".mp4", ".m4v"):
        return False
    info = _probe(path)
    if info is None:
        return True  # sin ffprobe no se puede verificar; MP4 directo
    return (info["vcodec"] == "h264"
            and info["acodec"] in ("aac", "")
            and 0 < info["width"] <= 854
            and 0 < info["height"] <= 480
            and info["bitrate"] <= 1500000)


def _retro_resolve(canal, archivo):
    carpetas = [c for _n, c, _nombre in _retro_canales()]
    if canal not in carpetas:
        raise ValueError("canal no válido")
    if (not archivo or archivo != os.path.basename(archivo)
            or "/" in archivo or "\\" in archivo
            or os.path.splitext(archivo)[1].lower() not in RETRO_EXTS):
        raise ValueError("archivo no válido")
    folder = os.path.join(RETRO_DIR, canal)
    path = os.path.realpath(os.path.join(folder, archivo))
    if os.path.dirname(path) != os.path.realpath(folder) \
            or not os.path.isfile(path):
        raise LookupError("capítulo no encontrado")
    return folder, path


def _retro_cache_path(canal, path):
    st = os.stat(path)
    clave = "%s|%s|%s|%s" % (canal, os.path.basename(path),
                             st.st_mtime, st.st_size)
    nombre = hashlib.sha1(clave.encode("utf-8")).hexdigest()[:20] + ".mp4"
    return os.path.join(RETRO_CACHE, canal, nombre)


def _transcode_worker(src, dest):
    ffmpeg = _ffmpeg()
    part = dest + ".part.mp4"
    try:
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        print(f"[{datetime.now():%H:%M:%S}] Retro TV: convirtiendo "
              f"{os.path.basename(src)} a 480p para la tablet…", flush=True)
        cmd = [ffmpeg, "-y", "-v", "error", "-i", src,
               "-map", "0:v:0", "-map", "0:a:0?",
               "-vf", "scale=854:480:force_original_aspect_ratio=decrease"
                      ":force_divisible_by=2,fps=30",
               "-c:v", "libx264", "-profile:v", "main", "-level", "3.1",
               "-preset", "veryfast", "-crf", "23",
               "-maxrate", "1200k", "-bufsize", "2400k",
               "-pix_fmt", "yuv420p",
               "-c:a", "aac", "-b:a", "128k", "-ac", "2", "-ar", "44100",
               "-movflags", "+faststart", part]
        subprocess.run(cmd, check=True, capture_output=True, timeout=3600)
        os.replace(part, dest)
        with _transcode_lock:
            _transcode_state[dest] = {"listo": True, "error": ""}
        print(f"[{datetime.now():%H:%M:%S}] Retro TV: listo "
              f"{os.path.basename(src)}", flush=True)
    except Exception as e:
        try:
            if os.path.exists(part):
                os.remove(part)
        except OSError:
            pass
        with _transcode_lock:
            _transcode_state[dest] = {
                "listo": False,
                "error": "no se pudo convertir el capítulo"}
        print(f"[{datetime.now():%H:%M:%S}] Retro TV: falló la "
              f"conversión de {os.path.basename(src)}: {e}", flush=True)


def retro_preparar(canal, archivo):
    """Estado del capítulo: listo para reproducir o convirtiéndose."""
    _folder, path = _retro_resolve(canal, archivo)
    base = {"canal": canal, "archivo": archivo,
            "transcodificacion": _ffmpeg() is not None}
    if _retro_apto(path):
        base.update({"listo": True, "preparando": False, "error": ""})
        return base
    dest = _retro_cache_path(canal, path)
    if os.path.isfile(dest) and os.path.getsize(dest) > 0:
        base.update({"listo": True, "preparando": False, "error": ""})
        return base
    if _ffmpeg() is None:
        base.update({"listo": False, "preparando": False,
                     "error": "ffmpeg no está en la PC"})
        return base
    with _transcode_lock:
        estado = _transcode_state.get(dest)
        if estado and estado.get("error"):
            base.update({"listo": False, "preparando": False,
                         "error": estado["error"]})
            return base
        if not estado:
            _transcode_state[dest] = {"listo": False, "error": ""}
            threading.Thread(target=_transcode_worker,
                             args=(path, dest), daemon=True).start()
    base.update({"listo": False, "preparando": True, "error": ""})
    return base


def serve_retro_video(handler, canal, archivo, head_only=False):
    folder, path = _retro_resolve(canal, archivo)
    if _retro_apto(path):
        handler._serve_media(folder, RETRO_EXTS, archivo, "video/mp4",
                             head_only=head_only)
        return
    dest = _retro_cache_path(canal, path)
    if os.path.isfile(dest) and os.path.getsize(dest) > 0:
        handler._serve_media(os.path.dirname(dest), (".mp4",),
                             os.path.basename(dest), "video/mp4",
                             head_only=head_only)
        return
    estado = retro_preparar(canal, archivo)
    if estado.get("error"):
        handler._json({"error": estado["error"]}, 503)
    else:
        handler._json({"error": "preparando", "preparando": True}, 503)


def retro_readout_lines():
    lineas = []
    try:
        guia = retro_guia()
    except Exception:
        guia = []
    for canal in guia:
        caps = canal.get("capitulos", 0)
        lineas.append(
            "  Retro TV CH %02d %s: %d capítulo%s%s"
            % (canal.get("canal", 0), canal.get("nombre", ""),
               caps, "" if caps == 1 else "s",
               " (sin capítulos)" if caps == 0 else ""))
    lineas.append(
        "  Retro TV: capítulos en retro-tv\\<canal>\\ · "
        "transcodificación 480p: %s"
        % ("sí" if _ffmpeg() else "no (falta ffmpeg)"))
    if _retro_tv is None:
        lineas.append("  Retro TV: falta retro_tv.py junto al puente "
                      "(guía de respaldo activa)")
    return lineas


class Handler(BaseHTTPRequestHandler):
    def _json(self, obj, code=200):
        body = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, X-Tablet-Token")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _authorized(self, extra=None):
        # Acepta el token por header, cuerpo JSON o query, sin importar
        # mayúsculas: teclearlo en la tablet no debe fallar por eso.
        candidates = [self.headers.get("X-Tablet-Token") or "", extra or ""]
        return any(c.strip().lower() == TOKEN.lower() for c in candidates)

    def _media_list(self, folder, exts):
        os.makedirs(folder, exist_ok=True)
        items = []
        for name in sorted(os.listdir(folder), key=str.lower):
            path = os.path.join(folder, name)
            if not os.path.isfile(path):
                continue
            stem, ext = os.path.splitext(name)
            if ext.lower() not in exts:
                continue
            items.append({
                "file": name,
                "name": stem.replace("_", " "),
                "size": os.path.getsize(path),
            })
        return items

    def _videos_list(self):
        return self._media_list(VIDEOS, VIDEO_EXTS)

    def _musica_list(self):
        # Música (v8.3): mp3/m4a en musica/, con portada (jpg/png
        # mismo nombre) si existe junto a la pista; si no, "".
        os.makedirs(MUSICA, exist_ok=True)
        names = sorted(os.listdir(MUSICA), key=str.lower)
        covers = {}
        for name in names:
            if not os.path.isfile(os.path.join(MUSICA, name)):
                continue
            stem, ext = os.path.splitext(name)
            if ext.lower() in COVER_EXTS:
                covers.setdefault(stem.lower(), name)
        items = []
        for name in names:
            path = os.path.join(MUSICA, name)
            if not os.path.isfile(path):
                continue
            stem, ext = os.path.splitext(name)
            if ext.lower() not in AUDIO_EXTS:
                continue
            items.append({
                "file": name,
                "name": stem.replace("_", " "),
                "size": os.path.getsize(path),
                "cover": covers.get(stem.lower(), ""),
            })
        return items

    def _peliculas_list(self):
        # Películas (v8.1, mkv desde v8.4): en peliculas/, con portada
        # (jpg/png mismo nombre) y descripción (txt mismo nombre,
        # primera línea) si existen junto al archivo.
        os.makedirs(PELICULAS, exist_ok=True)
        items = []
        for name in sorted(os.listdir(PELICULAS), key=str.lower):
            path = os.path.join(PELICULAS, name)
            if not os.path.isfile(path):
                continue
            stem, ext = os.path.splitext(name)
            if ext.lower() not in PELICULA_EXTS:
                continue
            poster = ""
            for pext in IMAGE_EXTS:
                if os.path.isfile(os.path.join(PELICULAS, stem + pext)):
                    poster = stem + pext
                    break
            descripcion = ""
            try:
                with open(os.path.join(PELICULAS, stem + ".txt"),
                          encoding="utf-8") as f:
                    descripcion = f.readline().strip()
            except OSError:
                pass
            items.append({
                "file": name,
                "name": stem.replace("_", " "),
                "size": os.path.getsize(path),
                "poster": poster,
                "descripcion": descripcion,
            })
        return items

    def _serve_media(self, folder, exts, filename, content_type,
                     head_only=False):
        # Solo basename dentro de la carpeta: nada de rutas ni traversal.
        if (not filename or filename != os.path.basename(filename)
                or "/" in filename or "\\" in filename
                or os.path.splitext(filename)[1].lower() not in exts):
            return self._json({"error": "archivo no válido"}, 400)
        path = os.path.realpath(os.path.join(folder, filename))
        if os.path.dirname(path) != os.path.realpath(folder) \
                or not os.path.isfile(path):
            return self._json({"error": "archivo no encontrado"}, 404)
        size = os.path.getsize(path)
        start, end = 0, size - 1
        range_header = (self.headers.get("Range") or "").strip()
        partial = False
        if range_header:
            m = re.fullmatch(r"bytes=(\d*)-(\d*)", range_header)
            if not m or (m.group(1) == "" and m.group(2) == ""):
                self.send_response(416)
                self.send_header("Content-Range", f"bytes */{size}")
                self.send_header("Accept-Ranges", "bytes")
                self.send_header("Content-Length", "0")
                self.end_headers()
                return
            if m.group(1) == "":
                # Sufijo: últimos N bytes.
                count = int(m.group(2))
                if count <= 0:
                    start = size  # fuerza 416 abajo
                else:
                    start = max(0, size - count)
            else:
                start = int(m.group(1))
                if m.group(2) != "":
                    end = min(int(m.group(2)), size - 1)
            if start > end or start >= size:
                self.send_response(416)
                self.send_header("Content-Range", f"bytes */{size}")
                self.send_header("Accept-Ranges", "bytes")
                self.send_header("Content-Length", "0")
                self.end_headers()
                return
            partial = True
        length = end - start + 1 if size else 0
        self.send_response(206 if partial else 200)
        self.send_header("Content-Type", content_type)
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Length", str(length))
        if partial:
            self.send_header("Content-Range",
                             f"bytes {start}-{end}/{size}")
        self.end_headers()
        if head_only or length == 0:
            return
        try:
            with open(path, "rb") as f:
                f.seek(start)
                remaining = length
                while remaining > 0:
                    chunk = f.read(min(65536, remaining))
                    if not chunk:
                        break
                    self.wfile.write(chunk)
                    remaining -= len(chunk)
        except (BrokenPipeError, ConnectionResetError):
            pass  # la tablet cerró o buscó en otra parte del archivo

    def _serve_video(self, filename, head_only=False):
        self._serve_media(VIDEOS, VIDEO_EXTS, filename, "video/mp4",
                          head_only=head_only)

    def _serve_audio(self, filename, head_only=False):
        ext = os.path.splitext(filename or "")[1].lower()
        ctype = "audio/mp4" if ext == ".m4a" else "audio/mpeg"
        self._serve_media(MUSICA, AUDIO_EXTS, filename, ctype,
                          head_only=head_only)

    def _serve_cover(self, filename, head_only=False):
        ext = os.path.splitext(filename or "")[1].lower()
        ctype = "image/png" if ext == ".png" else "image/jpeg"
        self._serve_media(MUSICA, COVER_EXTS, filename, ctype,
                          head_only=head_only)

    def _serve_pelicula(self, filename, head_only=False):
        ext = os.path.splitext(filename or "")[1].lower()
        ctype = "video/x-matroska" if ext == ".mkv" else "video/mp4"
        self._serve_media(PELICULAS, PELICULA_EXTS, filename, ctype,
                          head_only=head_only)

    def _serve_poster(self, filename, head_only=False):
        ext = os.path.splitext(filename or "")[1].lower()
        ctype = "image/png" if ext == ".png" else "image/jpeg"
        self._serve_media(PELICULAS, IMAGE_EXTS, filename, ctype,
                          head_only=head_only)

    def _serve_wallpaper(self, filename, head_only=False):
        ext = os.path.splitext(filename or "")[1].lower()
        ctype = "image/png" if ext == ".png" else "image/jpeg"
        self._serve_media(WALLPAPERS, IMAGE_EXTS, filename, ctype,
                          head_only=head_only)

    def do_OPTIONS(self):
        self._json({})

    def do_GET(self):
        u = urlparse(self.path)
        if u.path == "/":
            try:
                with open(os.path.join(HERE, "index.html"), "rb") as f:
                    body = f.read()
                self.send_response(200)
                self.send_header("Content-Type", "text/html; charset=utf-8")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
            except OSError:
                self._json({"ok": True, "bridge": "the-dot-dashboard v1"})
        elif u.path in ("/the-dot-dashboard.apk", "/app.apk"):
            # Descarga directa de la app para instalarla en la tablet.
            try:
                with open(os.path.join(HERE, "the-dot-dashboard.apk"), "rb") as f:
                    body = f.read()
                self.send_response(200)
                self.send_header("Content-Type", "application/vnd.android.package-archive")
                self.send_header("Content-Disposition",
                                 'attachment; filename="the-dot-dashboard.apk"')
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
            except OSError:
                self._json({"error": "apk no encontrado"}, 404)
        elif u.path == "/version":
            # Versión de la app alojada junto al puente (version.txt:
            # primera línea versionCode, segunda versionName). La app la
            # compara con la instalada para ofrecer la actualización.
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            try:
                with open(VERSION_FILE, encoding="utf-8") as f:
                    lines = [ln.strip() for ln in f.read().splitlines()
                             if ln.strip()]
                code = int(lines[0])
                name = lines[1] if len(lines) > 1 else str(code)
            except (OSError, ValueError, IndexError):
                return self._json(
                    {"error": "no hay version.txt junto al puente"}, 404)
            self._json({"versionCode": code, "versionName": name})
        elif u.path == "/reply":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            rid = (q.get("id") or [""])[0]
            path = os.path.join(ANSWERS, rid + ".txt")
            if rid.isdigit() and os.path.exists(path):
                with open(path, encoding="utf-8") as f:
                    reply = f.read().strip()
                os.remove(path)
                return self._json({"reply": reply})
            self._json({"reply": None})
        elif u.path == "/videos":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._json({"videos": self._videos_list()})
        elif u.path == "/video":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_video((q.get("file") or [""])[0])
        elif u.path == "/peliculas":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._json({"peliculas": self._peliculas_list()})
        elif u.path == "/pelicula":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_pelicula((q.get("file") or [""])[0])
        elif u.path == "/poster":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_poster((q.get("file") or [""])[0])
        elif u.path == "/musica":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._json({"musica": self._musica_list()})
        elif u.path == "/cover":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_cover((q.get("file") or [""])[0])
        elif u.path == "/audio":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_audio((q.get("file") or [""])[0])
        elif u.path == "/wallpapers":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._json({"wallpapers": self._media_list(WALLPAPERS, IMAGE_EXTS)})
        elif u.path == "/wallpaper":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._serve_wallpaper((q.get("file") or [""])[0])
        elif u.path in ("/config", "/panel", "/shortcuts"):
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            if u.path == "/config":
                self._json(public_config())
            elif u.path == "/shortcuts":
                self._json({"shortcuts": public_shortcuts()})
            else:
                self._json(get_panel((q.get("which") or [""])[0]))
        elif u.path == "/avisos":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            self._json({"avisos": get_avisos()})
        elif u.path in ("/retro/guia", "/retro/preparar",
                        "/retro/video"):
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            try:
                if u.path == "/retro/guia":
                    self._json({"canales": retro_guia(),
                                "transcodificacion": _ffmpeg() is not None})
                elif u.path == "/retro/preparar":
                    self._json(retro_preparar(
                        (q.get("canal") or [""])[0],
                        (q.get("archivo") or [""])[0]))
                else:
                    serve_retro_video(
                        self, (q.get("canal") or [""])[0],
                        (q.get("archivo") or [""])[0])
            except ValueError as e:
                self._json({"error": str(e)}, 400)
            except LookupError as e:
                self._json({"error": str(e)}, 404)
        else:
            self._json({"error": "no"}, 404)

    def do_HEAD(self):
        u = urlparse(self.path)
        if u.path in ("/video", "/audio", "/wallpaper",
                        "/pelicula", "/poster", "/cover",
                        "/retro/video"):
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            if u.path == "/retro/video":
                try:
                    serve_retro_video(
                        self, (q.get("canal") or [""])[0],
                        (q.get("archivo") or [""])[0], head_only=True)
                except ValueError as e:
                    self._json({"error": str(e)}, 400)
                except LookupError as e:
                    self._json({"error": str(e)}, 404)
            elif u.path == "/cover":
                self._serve_cover((q.get("file") or [""])[0], head_only=True)
            elif u.path == "/pelicula":
                self._serve_pelicula((q.get("file") or [""])[0], head_only=True)
            elif u.path == "/poster":
                self._serve_poster((q.get("file") or [""])[0], head_only=True)
            elif u.path == "/wallpaper":
                self._serve_wallpaper((q.get("file") or [""])[0], head_only=True)
            elif u.path == "/video":
                self._serve_video((q.get("file") or [""])[0], head_only=True)
            else:
                self._serve_audio((q.get("file") or [""])[0], head_only=True)
        else:
            self._json({"error": "no"}, 404)

    def do_POST(self):
        u = urlparse(self.path)
        if u.path == "/voice":
            # Audio WAV binario desde la app de la tablet.
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                print(f"[{datetime.now():%H:%M:%S}] Token rechazado en /voice",
                      flush=True)
                return self._json({"error": "token"}, 401)
            length = int(self.headers.get("Content-Length") or 0)
            audio = self.rfile.read(length) if length > 0 else b""
            rid = str(int(time.time() * 1000))
            os.makedirs(AUDIOS, exist_ok=True)
            with open(os.path.join(AUDIOS, rid + ".wav"), "wb") as f:
                f.write(audio)
            with open(QUEUE, "a", encoding="utf-8") as f:
                f.write(json.dumps(
                    {"id": rid, "text": "[audio]",
                     "audio": "audios/" + rid + ".wav",
                     "device": "old-tablet-app",
                     "ts": datetime.now().isoformat()},
                    ensure_ascii=False) + "\n")
            print(f"[{datetime.now():%H:%M:%S}] Llegó audio de la tablet "
                  f"({rid}, {len(audio)} bytes) -> audios/{rid}.wav",
                  flush=True)
            return self._json({
                "id": rid,
                "reply": "Te escuché. Se lo paso a Muse y te aviso en cuanto responda.",
            })
        if u.path == "/wallpaper":
            q = parse_qs(u.query)
            if not self._authorized((q.get("token") or [""])[0]):
                return self._json({"error": "token"}, 401)
            name = os.path.basename((q.get("name") or ["wallpaper.jpg"])[0])
            stem, ext = os.path.splitext(name)
            if ext.lower() not in IMAGE_EXTS:
                return self._json({"error": "solo jpg o png"}, 400)
            stem = re.sub(r"[^A-Za-z0-9._-]+", "_", stem).strip("._") or "wallpaper"
            name = stem + ext.lower()
            length = int(self.headers.get("Content-Length") or 0)
            if length <= 0 or length > 25 * 1024 * 1024:
                return self._json({"error": "tamaño no válido"}, 400)
            body = self.rfile.read(length)
            os.makedirs(WALLPAPERS, exist_ok=True)
            with open(os.path.join(WALLPAPERS, name), "wb") as f:
                f.write(body)
            print(f"[{datetime.now():%H:%M:%S}] Wallpaper subido: {name} ({len(body)} bytes)", flush=True)
            return self._json({"ok": True, "file": name, "size": len(body)})
        length = int(self.headers.get("Content-Length") or 0)
        try:
            data = json.loads(self.rfile.read(length) or b"{}")
        except ValueError:
            data = {}
        if not self._authorized(str(data.get("token", ""))
                                or (parse_qs(u.query).get("token")
                                    or [""])[0]):
            print(f"[{datetime.now():%H:%M:%S}] Token rechazado "
                  f"(header={self.headers.get('X-Tablet-Token')!r} "
                  f"cuerpo={data.get('token')!r})", flush=True)
            return self._json({"error": "token"}, 401)
        if u.path == "/shortcut":
            sid = str(data.get("id", "")).strip().lower()
            try:
                s = open_shortcut(sid)
            except ValueError as e:
                return self._json({"ok": False, "error": str(e)}, 400)
            except LookupError as e:
                return self._json({"ok": False, "error": str(e)}, 404)
            except OSError as e:
                return self._json(
                    {"ok": False,
                     "error": "no pude abrirlo en esta PC: " + str(e)},
                    500)
            print(f"[{datetime.now():%H:%M:%S}] Shortcut abierto: "
                  f"{s['id']} ({s['label']})", flush=True)
            return self._json({"ok": True, "id": s["id"],
                               "label": s["label"]})
        if u.path == "/ask":
            text = str(data.get("text", "")).strip()
            local = local_answer(text)
            if local:
                return self._json({"reply": local})
            rid = str(int(time.time() * 1000))
            with open(QUEUE, "a", encoding="utf-8") as f:
                f.write(json.dumps(
                    {"id": rid, "text": text, "device": data.get("device"),
                     "ts": datetime.now().isoformat()},
                    ensure_ascii=False) + "\n")
            print(f"[{datetime.now():%H:%M:%S}] Xoom pregunta ({rid}): {text}", flush=True)
            return self._json({
                "id": rid,
                "reply": "Se lo paso a Muse y te aviso en cuanto responda.",
            })
        self._json({"error": "no"}, 404)

    def log_message(self, *args):
        pass


if __name__ == "__main__":
    os.makedirs(ANSWERS, exist_ok=True)
    os.makedirs(VIDEOS, exist_ok=True)
    os.makedirs(MUSICA, exist_ok=True)
    os.makedirs(WALLPAPERS, exist_ok=True)
    os.makedirs(PELICULAS, exist_ok=True)
    for _num, _carpeta, _nombre in _retro_canales():
        os.makedirs(os.path.join(RETRO_DIR, _carpeta), exist_ok=True)
    ip = lan_ip()
    print("=" * 56, flush=True)
    print("  PUENTE THE DOT DASHBOARD (déjame abierto)")
    print(f"  En la tablet, Config -> dirección:  http://{ip}:{PORT}")
    print(f"  Token (Config):  {TOKEN}")
    print("  Personaliza: config.json + panel-left.txt")
    print("  Shortcuts PC: %d botones (targets solo en config.json)"
          % len(get_shortcuts()))
    print("  Películas propias: MP4 en peliculas/ + portada JPG/PNG mismo nombre")
    print("  Retro TV: tus series en retro-tv/<canal>/ (canales en config.json)")
    print("  Música: MP3/M4A en musica/ + portada JPG/PNG mismo nombre")
    print("  Videos: MP4 en videos/ | Wallpapers: JPG/PNG en wallpapers/")
    print("  Avisos: un recordatorio por línea en avisos.txt (HH:MM | texto)")
    print("  Clima: local en la tablet (ciudad/coordenadas en config.json)")
    for _linea in retro_readout_lines():
        print(_linea)
    print("=" * 56, flush=True)
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
