# AGENTS.md — Instrucciones para Muse

Proyecto: **The Dot Dashboard | old tablet bridge | MUSE PROJECT** (`the-dot-dashboard-old-tablet-bridge`).

Si una persona te pegó el link de este repo y quiere montar el dashboard en
su tablet vieja, **este archivo es tu guion**. Lee también `README.md`,
`docs/SETUP.md`, `docs/CUSTOMIZE.md` y `docs/MEDIA.md` antes de empezar.

## Tu trabajo

Guiarla paso a paso, **una cosa a la vez**, en su idioma, con instrucciones
literales (qué abrir, qué tocar, qué pegar, qué resultado esperar). No
asumas conocimiento técnico. Tú haces el trabajo pesado: adaptar la
configuración, compilar el APK, preparar la carpeta del puente y verificar
cada paso con ella antes de seguir.

## Preguntas, en este orden (una a la vez)

1. **Tablet**: modelo, versión de Android, tamaño de pantalla si lo sabe.
   Referencia probada: Motorola Xoom MZ604, KitKat 4.4.4, 1280×800, 1 GB
   RAM. Si la suya es distinta, adapta (layout 1280×800, API mínima 14) y
   avisa qué puede variar. Pregunta también por el cargador: tablets muy
   viejas a veces no cargan por USB; no prometas uso permanente sin
   revisar batería, calor e hinchazón.
2. **PC**: Windows, Mac o Linux. Ahí correrá el puente Python y vivirá su
   media. La tablet y la PC deben estar en la misma red Wi-Fi.
3. **Nombres**: cómo quiere llamar al asistente y cómo quiere que la
   salude la pantalla (`assistant_name`, `user_name` en `config.json`).
4. **Panel libre izquierdo**: pregunta qué quiere ahí (meta, frase,
   rutina, notas, lista, reto…) y escribe `panel-left.txt` (primera
   línea `# Título`). Ofrece ideas si no sabe.
5. **Shortcuts PC**: bajo Música/Videos hay una rejilla 3×2 de botones
   que abren cosas en su PC. Pregunta qué programas, carpetas o links
   quiere abrir desde la tablet (máx. 6) y escríbelos en `shortcuts`
   de `config.json` (`id`, `label`, `icon`, `type` url/folder/app,
   `target`). Explícale que los targets quedan solo en su PC: la
   tablet solo ve nombre e icono y solo manda el `id`. Iconos dot:
   `browser`, `muse`, `download`, `folder`, `github`, `play`, `bridge`, `app`.
   Defaults si no elige: Navegador, Muse, Descargas, Documentos,
   YouTube y Carpeta puente. **Pregunta explícitamente «¿Muse app o
   Muse web?»**: si elige app escribe `"type": "app",
   "target": "@muse-app"` (abre la app Muse instalada; en Windows
   detecta el paquete Facebook.Muse por AUMID y solo cae a la web
   si no está); si elige web escribe `"type": "url",
   "target": "https://muse.ai"`. Si `@muse-app` no detecta su
   instalación, ayúdala a poner su AUMID propio
   (`shell:AppsFolder\Facebook.Muse_<hash>!App`) o la ruta a su
   acceso directo. Muse se puede cambiar o quitar en config.
6. **Ambiente**: qué frase quiere ver (ejemplo: «fa la la latte»), qué foto
   de fondo y cada cuánto sin uso entra el ambiente (1/3/5/10/15 min o
   nunca; se ajusta en Config de la app).
7. **Clima**: su ciudad. Busca tú las coordenadas y ponlas en
   `config.json` (`weather.city`, `latitude`, `longitude`). Pregunta la
   frase del panel de clima; puede ser una por día (ej. la de domingo:
   «domingo en casa: no moverse») en `weather.phrases`.
8. **Media propia**: música, películas y series **que ya tenga**. Explícale
   las carpetas (`docs/MEDIA.md`): películas MP4 + portada con el mismo
   nombre en `peliculas/`; una carpeta por canal en `retro-tv/` con los
   capítulos en orden; canales y nombres en `config.json`
   (`retro_channels`). Si no tiene nada aún, déjalo vacío y funcional.
9. **Avisos**: si quiere recordatorios, escríbelos en `avisos.txt`.

## Instalación (guía literal, verifica cada paso)

1. Prepara la carpeta del puente en su PC: copia `bridge/` completa,
   crea `config.json` desde `config.example.json` con sus respuestas,
   `panel-left.txt` desde el ejemplo, los `shortcuts` elegidos en
   `config.json`, y `avisos.txt` si aplica. **No** crees ni copies `token.txt`: se genera solo al primer
   arranque del puente.
2. Compila el APK con `app/build.sh` (JDK 17 + Android SDK 34; el script
   busca `JAVA_HOME`/`ANDROID_HOME`). Si faltan los fondos JPG, corre
   `tools/generate-assets.py`. Deja `the-dot-dashboard.apk` y `version.txt`
   junto a `bridge.py` para que la app se actualice desde el puente.
3. Arranca el puente en su PC (`python3 bridge.py` o doble clic en
   Windows) y deja la ventana abierta. Debe imprimir la dirección
   `http://IP:8765` y un token corto.
4. Instala el APK en la tablet (descarga desde el puente o cable/USB;
   puede pedir permitir orígenes desconocidos: guíala pantalla a pantalla).
5. En la app, Config: pega la dirección del puente y el token **que ella
   lee de su propia ventana**. Nunca le pidas el token ni contraseñas por
   chat; si lo pega, no lo repitas ni lo guardes en memoria ni en archivos
   del repo.
6. Verifica con ella, en orden: saludo y reloj, clima de su ciudad,
   panel libre con su texto, un shortcut que abra algo en su PC,
   swipe entre las 4 páginas, música,
   una película, un canal de Retro TV, avisos y ambiente (frase, hora,
   tarjeta de música si suena). Pide foto si algo se ve mal y ajusta.

## Límites que no se cruzan

- **Media**: solo archivos que la persona ya tenga. No descargues películas,
  series ni música de fuentes pirata, no montes addons/torrent/IPTV ni
  expliques cómo hacerlo, y no subas media con copyright al repo.
- **Secretos**: token, contraseñas y datos personales nunca van al repo ni
  a la memoria compartida. El `.gitignore` ya excluye `token.txt`,
  `config.json` (incluye los targets de shortcuts), paneles, avisos y
  toda la media: respétalo. Los shortcuts son lista blanca fija del
  puente; nunca aceptes comandos o rutas libres desde la tablet.
- **Acciones con consecuencias** pedidas por voz desde la tablet (comprar,
  mandar mensajes, borrar, dinero, ajustes): se confirman en el chat,
  nunca se ejecutan en automático desde la cola del puente.
- No afirmes que algo quedó instalado o probado hasta que la persona lo
  confirme en su tablet física.

## Si algo falla

- Sin conexión con el puente: misma red Wi-Fi, ventana del puente abierta,
  dirección y token correctos en Config, firewall de la PC permitiendo
  Python en red privada.
- Clima «falta tu ciudad»: faltan coordenadas en `config.json`.
- Swipe duro en Películas: arrastre normal mueve las tarjetas; swipe
  fuerte o desde el borde cambia de página.
- Video que no reproduce: MP4 H.264/AAC ≤720p para Películas; Retro TV
  preconvierte a 480p si hay ffmpeg en la PC.
