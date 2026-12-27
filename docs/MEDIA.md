# Tu media: películas, Retro TV, música y videos

Todo el contenido lo pones **tú, desde tus propios archivos**, en carpetas
junto a `bridge.py` en tu PC. El proyecto no descarga nada de internet, no
trae addons, torrent ni IPTV. La media está en `.gitignore`: nunca se sube
al repo.

## Películas (página 2)

Carpeta `bridge/peliculas/`:

```
peliculas/
  Mi Pelicula (2024).mp4
  Mi Pelicula (2024).jpg      <- portada, mismo nombre
  Mi Pelicula (2024).txt      <- descripción opcional
```

- Formato fiable en tablet vieja: **MP4 H.264 + AAC, hasta 720p**.
- Portada vertical JPG/PNG con el mismo nombre del video.
- La app recuerda dónde ibas («Seguir viendo») y puede descargar la
  película a la tablet con el botón ↓.

## Retro TV (página 3)

Una carpeta por canal en `bridge/retro-tv/`, capítulos en orden alfabético
(nómbralos `01`, `02`, `03`…):

```
retro-tv/
  canal-02/
    01 - Piloto.mp4
    02 - Segundo.mp4
  canal-03/
    01 - Piloto.mp4
```

Los canales (número, carpeta, nombre en la guía) se definen en
`config.json` → `retro_channels`. La programación es continua desde
medianoche: al sintonizar entras en el capítulo y minuto que tocaría estar
al aire, como TV de verdad.

- Directo si el archivo es MP4 H.264/AAC ≤854×480 y ~1.5 Mbps.
- Si no, el puente lo preconvierte a 480p en `retro-tv-cache/` (necesita
  ffmpeg en la PC; la primera vez tarda, luego queda cacheado).

## Música

Carpeta `bridge/musica/`: MP3/M4A y, si quieres portada, JPG/PNG con el
mismo nombre. Suena en la página Principal y su tarjeta aparece en el modo
ambiente.

## Videos y wallpapers

- `bridge/videos/`: MP4 cortos para la tarjeta Videos.
- `bridge/wallpapers/`: JPG/PNG 1280×800 para el botón Fondo; también
  puedes subir uno desde la app.

## Qué no hacer

No subas películas, series, música ni fotos con copyright a un repo
público, y no uses este proyecto para montar fuentes pirata. Si Muse te
ayuda a montar tu biblioteca, trabajará solo con archivos que ya tengas.
