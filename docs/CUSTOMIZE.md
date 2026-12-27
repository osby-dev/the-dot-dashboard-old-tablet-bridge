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

Sin coordenadas, el panel de clima pide tu ciudad en vez de adivinar una.
Pídele a Muse que busque las coordenadas de tu ciudad y las ponga por ti.

## Paneles libres

- `panel-left.txt` — columna izquierda alta de la página Principal.
- `panel-free.txt` — panel bajo Música/Videos.

Formato: primera línea `# Título`, el resto es texto libre con saltos de
línea. Ideas: tu meta de la semana, una frase, tu rutina, notas del día,
el menú de hoy, una lista corta, el reto que estés siguiendo. Muse te
pregunta qué quieres y lo escribe por ti; también puede actualizarlo
cuando se lo pidas en el chat.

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
