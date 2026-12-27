# Personalización

Casi todo se cambia en archivos simples junto al puente, **sin recompilar**.
Edita, reinicia el puente si cambiaste `config.json`, y la tablet recoge
los cambios en el siguiente refresco (o al salir del ambiente).

## `bridge/config.json`

Copia `config.example.json` a `config.json` y edita:

| Campo | Qué hace | Ejemplo |
|---|---|---|
| `assistant_name` | Nombre del asistente en la barrita y respuestas | `"Muse"` |
| `user_name` | Tu nombre en el saludo (vacío = solo «Buenos días») | `"Alex"` |
| `ambient_phrase` | Frase del modo ambiente, bajo el saludo | `"fa la la latte"` |
| `weather.city` | Ciudad que se muestra en clima y ambiente | `"Tu ciudad"` |
| `weather.city_short` | Sigla corta junto a la fecha (opcional) | `"CDMX"` |
| `weather.latitude` / `longitude` | Coordenadas para Open-Meteo | `19.4326`, `-99.1332` |
| `weather.phrase` | Frase fija del panel de clima (opcional) | `""` |
| `weather.phrases.sunday`… | Frase por día de la semana | `"domingo en casa: no moverse"` |
| `retro_channels` | Canales de Retro TV: número, carpeta y nombre | ver ejemplo |
| `shortcuts` | Botones Shortcuts PC (máx. 6): id, label, icon, type, target | ver abajo |

Sin coordenadas, el panel de clima pide tu ciudad en vez de adivinar una.
Pídele a Muse que busque las coordenadas de tu ciudad y las ponga por ti.

## Panel libre izquierdo

- `panel-left.txt` — columna izquierda alta de la página Principal.

Formato: primera línea `# Título`, el resto es texto libre con saltos de
línea. Ideas: tu meta de la semana, una frase, tu rutina, notas del día,
el menú de hoy, una lista corta, el reto que estés siguiendo. Muse te
pregunta qué quieres y lo escribe por ti; también puede actualizarlo
cuando se lo pidas en el chat.

## Shortcuts PC

Bajo Música/Videos hay una rejilla 3×2 de botones con iconos dot que
abren cosas **en tu PC**. Se configuran en `shortcuts` de
`config.json` (máx. 6):

```json
"shortcuts": [
  {"id": "navegador", "label": "Navegador", "icon": "browser",
   "type": "app", "target": "@browser"},
  {"id": "descargas", "label": "Descargas", "icon": "download",
   "type": "folder", "target": "~/Downloads"},
  {"id": "mi-programa", "label": "Mi programa", "icon": "app",
   "type": "app", "target": "C:\\Ruta\\a\\programa.exe"},
  {"id": "mi-link", "label": "Mi link", "icon": "play",
   "type": "url", "target": "https://example.com"}
]
```

- `type`: `url` (solo http/https), `folder` (carpeta o archivo local,
  acepta `~/...`) o `app` (programa instalado: ruta completa, nombre
  en el PATH, nombre de app en macOS, `@browser` para el navegador
  del sistema o `@muse-app` para la app Muse). `@bridge` como
  target de carpeta = carpeta del puente.
- **Muse, app o web (a tu elección)**: el shortcut Muse puede abrir
  la **app** (`"type": "app", "target": "@muse-app"`: en Windows busca
  el paquete instalado Facebook.Muse y lo abre por su AUMID; en Mac
  abre Muse.app; si no encuentra la app, cae a la web) o la **web**
  (`"type": "url", "target": "https://muse.ai"`). Muse te pregunta
  «¿Muse app o Muse web?» al montar tu tablet y escribe tu elección.
  Si `@muse-app` no detecta tu instalación en Windows, pon tu propio
  AUMID como target: `"shell:AppsFolder\\Facebook.Muse_<hash>!App"`
  (el hash sale del nombre de la carpeta del paquete en
  `C:\\Program Files\\WindowsApps`), o la ruta a tu `Muse.lnk`/`.exe`.
- `icon`: `browser`, `muse`, `download`, `folder`, `github`, `play`,
  `bridge` o `app` (puntos blancos con acento rojo, sin logos).
- **Seguridad**: los `target` viven solo en tu PC. La tablet recibe
  únicamente `id`/`label`/`icon` y al tocar solo manda el `id`; el
  puente valida contra esta lista blanca con tu token y nunca ejecuta
  comandos libres. Sin campo `shortcuts` usa los defaults (Navegador,
  Muse, Descargas, Documentos, YouTube, Carpeta puente); lista
  vacía `[]` = sin botones. Muse viene por defecto abriendo la app
  si está instalada (`@muse-app`); si prefieres la web, cámbialo a
  `"type": "url", "target": "https://muse.ai"`, o quítalo.
- Pídele a Muse que te pregunte qué quieres abrir y lo escriba por ti;
  reinicia el puente tras editar `config.json`.

## Avisos

`avisos.txt`, un recordatorio por línea:

```
09:00 | Revisar la agenda del día
Regar las plantas
```

La hora es opcional. Líneas con `#` son comentarios.

## Ambiente

- Frase: `ambient_phrase` en `config.json`.
- Fondo: la app trae uno genérico; puedes poner fotos tuyas en
  `wallpapers/` y elegirlas con el botón Fondo, o reemplazar
  `app/res/drawable-nodpi/ambiente.jpg` (1280×800) y recompilar.
- Tiempo sin uso: botón Config en la app (1/3/5/10/15 min o Nunca).
- Si suena música, aparece la tarjeta «SONANDO» con track y progreso.

## Nombre de la app y diseño

El nombre visible («The Dot Dashboard | old tablet bridge | MUSE PROJECT») está en `app/AndroidManifest.xml`
(`android:label`). El diseño es monocromo con rojo intenso, fuentes Space
Mono y DotGothic16 (OFL, en `app/assets/fonts/`). Cambiar colores o layout
es tocar `MainActivity.java`: pídeselo a Muse con una foto de cómo se ve.
