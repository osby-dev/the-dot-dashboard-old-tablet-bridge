# The Dot Dashboard | old tablet bridge | MUSE PROJECT

Repo: `the-dot-dashboard-old-tablet-bridge`

Revive una tablet Android vieja y conviértela en una pantalla de escritorio
con Muse: reloj, clima de tu ciudad, un panel libre que tú defines,
Shortcuts PC para abrir programas/carpetas/links de tu computadora desde
la tablet, música, tus películas, una Retro TV con tus propias series,
avisos y modo ambiente.

> **¿Tienes Muse?** Pega el link de este repo en tu chat de Muse y dile
> «quiero montar esto en mi tablet». Muse lee `AGENTS.md` y te guía paso a
> paso: te pregunta qué quieres en cada panel, adapta la configuración,
> compila la app y te ayuda a instalarla. No necesitas saber programar.

![Dashboard](docs/gallery/dashboard.png)

## Qué trae

Cuatro páginas con swipe (desliza o usa las flechas/puntitos de abajo):

1. **Principal** — barrita para hablar/escribir a Muse, saludo, reloj,
   panel de clima con tu ciudad y tu frase, **un panel libre** que tú
   defines (una meta, notas, tu rutina, lo que quieras), música y videos
   de tu PC, y **Shortcuts PC**: 6 botones con iconos dot que abren
   programas, carpetas o links en tu computadora (tú eliges cuáles).
2. **Películas** — tu biblioteca local estilo catálogo: portadas, seguir
   viendo y reproducción desde tu PC. Tú pones tus propios archivos.
3. **Retro TV** — una TV CRT con canales: cada canal es una carpeta con
   capítulos de una serie tuya y programación continua, como TV de verdad.
   Al cambiar de canal entras en el capítulo y minuto que tocaría al aire.
4. **Avisos** — recordatorios simples desde un archivo de texto.

Y **modo ambiente**: foto a pantalla completa, hora grande, tu frase
(por ejemplo «fa la la latte»), clima, fecha viva y la canción que suena.
Entra solo tras el tiempo sin uso que elijas (1–15 min o nunca) y cancela
todo el trabajo de fondo para no gastar la tablet vieja; al tocar, todo se
reactiva y se actualiza.

| Ambiente | Clima |
|---|---|
| ![Ambiente](docs/gallery/ambiente.png) | ![Clima](docs/gallery/clima.png) |

| Películas | Retro TV | Avisos |
|---|---|---|
| ![Películas](docs/gallery/peliculas.png) | ![Retro TV](docs/gallery/retro-tv.png) | ![Avisos](docs/gallery/avisos.png) |

Video promocional: `docs/promo.mp4` *(si aún no está en el repo, la galería
de arriba muestra cada pantalla)*.

## Cómo funciona

```
Tablet vieja (app Android)  ──Wi-Fi──►  Tu PC (bridge/bridge.py)
   cara, voz, reproductor                archivos, paneles, cola para Muse
        │
        └── clima directo a Open-Meteo (sin pasar por la PC)
```

- La **app** es nativa y ligera (una sola Activity, sin librerías pesadas),
  pensada para hardware justo: referencia Motorola Xoom MZ604, Android
  KitKat 4.4.4, 1280×800, 1 GB de RAM. Debería andar en tablets parecidas.
- El **puente** es un solo archivo Python (solo librería estándar) que corre
  en tu PC Windows/Mac/Linux y sirve tu música, películas, paneles y avisos
  por tu red local, con un token corto que solo tú conoces.
- **Muse** lee la cola de preguntas del puente y deja respuestas que la
  tablet recoge sola. Las acciones con consecuencias se confirman en chat.

## Personalízalo sin recompilar

Casi todo vive en archivos simples junto al puente (ver
[docs/CUSTOMIZE.md](docs/CUSTOMIZE.md)):

- `config.json` — nombre del asistente, tu nombre, frase de ambiente,
  ciudad y coordenadas del clima, frase del panel de clima (por día de la
  semana si quieres, ej. la de domingo), canales de Retro TV y tus
  `shortcuts` (programas/carpetas/links que abre la tablet en tu PC;
  los targets viven solo en este archivo, la tablet solo manda el id).
- `panel-left.txt` — el panel libre izquierdo. Primera línea
  `# Título`, el resto es el texto.
- `avisos.txt` — un recordatorio por línea: `HH:MM | texto`.
- Carpetas `peliculas/`, `musica/`, `videos/`, `wallpapers/` y
  `retro-tv/<canal>/` con **tus propios archivos** (ver
  [docs/MEDIA.md](docs/MEDIA.md)).

## Instalación

La ruta recomendada es con Muse guiándote (pega el link del repo en tu
chat). La ruta manual está en [docs/SETUP.md](docs/SETUP.md): compilar el
APK con `app/build.sh`, correr `bridge/bridge.py` en tu PC, instalar la app
en la tablet y poner dirección + token en Config.

## Reglas de la casa

- **Tu media es tuya.** Películas, series y música las pones tú desde tus
  archivos. Este proyecto no descarga contenido, no trae addons, torrent
  ni IPTV, y no debes subir media con copyright al repo (el `.gitignore`
  ya la excluye).
- **Tu token es tuyo.** Se genera en tu PC (`bridge/token.txt`, ignorado
  por git) y no se comparte ni se pega en chats.
- El clima usa [Open-Meteo](https://open-meteo.com) directo desde la
  tablet, con las coordenadas que tú pongas en `config.json`.

## Licencia

MIT (ver [LICENSE](LICENSE)). Fuentes Space Mono y DotGothic16 bajo SIL
Open Font License; certificados raíz ISRG públicos para que Android viejo
valide TLS.

---

## English summary

**The Dot Dashboard | old tablet bridge | MUSE PROJECT** turns an old Android tablet (reference:
Motorola Xoom MZ604, KitKat 4.4.4, 1280×800, 1 GB RAM) into a desk display
powered by Muse: clock, local weather for your city, a free panel you
define, PC shortcuts that open programs/folders/links on your computer
from the tablet, music, your own movie library, a Retro TV with channels made from
your own series, reminders, and a lightweight ambient mode. A small Python
bridge on your PC serves your files over your home network. Paste this
repo's link into Muse and it will walk you through setup and customization
step by step (see `AGENTS.md`). Your media stays yours: no downloads, no
addons, no torrent, no IPTV.
