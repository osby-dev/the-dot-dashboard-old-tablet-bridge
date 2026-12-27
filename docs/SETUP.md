# Instalación

La ruta fácil: pega el link del repo en Muse y deja que te guíe
(`AGENTS.md` es su guion). Esta es la ruta manual.

## Requisitos

- Tablet Android vieja en horizontal (referencia: Motorola Xoom MZ604,
  KitKat 4.4.4, 1280×800, 1 GB RAM; API mínima 14).
- PC Windows/Mac/Linux en la misma red Wi-Fi que la tablet, con Python 3.
- Para compilar: JDK 17 y Android SDK (platform android-34, build-tools 34).
  Muse puede compilar por ti si se lo pides.

## 1. Prepara el puente en tu PC

Copia la carpeta `bridge/` a tu PC (ej. `Documentos/TheDotDashboard/`).
Dentro, crea tus archivos desde los ejemplos:

- `config.example.json` → `config.json` con tus nombres, ciudad, canales
  y shortcuts PC (ver [CUSTOMIZE.md](CUSTOMIZE.md)).
- `panel-left.example.txt` → `panel-left.txt`
- `avisos.example.txt` → `avisos.txt` (opcional)

Pon tu media en `peliculas/`, `musica/`, `videos/`, `wallpapers/` y
`retro-tv/<canal>/` (ver [MEDIA.md](MEDIA.md)). Puede quedar vacío.

## 2. Compila la app

```bash
bash app/build.sh
```

Genera `app/the-dot-dashboard.apk`. Si faltan los fondos JPG, el script corre
`tools/generate-assets.py` (requiere Pillow). Copia el APK y
`bridge/version.txt` junto a `bridge.py` en tu PC: así la app se actualiza
desde el botón Actualizar.

## 3. Arranca el puente

```bash
cd bridge
python3 bridge.py
```

En Windows también vale doble clic en `bridge.py`. Deja la ventana abierta.
Imprime algo como:

```
PUENTE THE DOT DASHBOARD (déjame abierto)
En la tablet, Config -> dirección:  http://192.168.x.x:8765
Token (Config):  abc123
```

El token se genera solo la primera vez y queda en `token.txt`. No lo
compartas: es la llave de tu puente en tu red local.

## 4. Instala en la tablet

Pasa el APK a la tablet (cable USB, o descarga `http://IP-DE-TU-PC:8765/app.apk`
desde el navegador de la tablet) e instálalo. Android viejo puede pedir
permitir «orígenes desconocidos»: acéptalo solo para esta instalación.

## 5. Conecta

Abre **The Dot Dashboard | old tablet bridge | MUSE PROJECT**, toca **Config** y escribe la dirección y el token
que imprimió el puente. Elige cada cuánto sin uso entra el modo ambiente y
guarda. Deben cargar saludo, clima, panel libre, shortcuts, música y
avisos. Toca un shortcut y confirma que se abre en tu PC.

## Problemas comunes

- **«Sin conexión con el puente»**: misma red Wi-Fi, ventana del puente
  abierta, dirección/token correctos, firewall permitiendo Python en red
  privada.
- **Clima «falta tu ciudad»**: pon `latitude`/`longitude` en `config.json`
  y reinicia el puente.
- **La tablet no carga por USB**: algunas tablets viejas (la Xoom original)
  necesitan su cargador de pin; revisa batería e hinchazón antes de dejarla
  encendida permanente.
