# StampCam

Cámara para Android que **graba video y toma fotos con la fecha y la hora incrustadas** en la esquina que elijas, con muchos estilos de tipografía y color. Hecha con Kotlin, Jetpack Compose y CameraX.

## Qué hace

- **Foto y video** con el sello pintado dentro de la imagen (no es una capa aparte).
- **6 posiciones**: las 4 esquinas y arriba/abajo al centro.
- **12 estilos listos** (Cámara 90, LCD verde, Neón, VHS, Máquina, Elegante…) y personalización total.
- **22 tipografías** incluidas, entre ellas dos de 7 segmentos dibujadas en código (*Digital* y *LCD*). Más fuentes opcionales (ver abajo).
- **32 colores + 9 degradados**, opacidad, tamaño, sombra, contorno, resplandor y fondo (oscuro, claro o sólido).
- **8 formatos de fecha y 4 de hora**, modo de dos líneas, MAYÚSCULAS y un texto extra (por ejemplo, el nombre de una obra).
- Vista previa en vivo idéntica al resultado, incluso si giras el teléfono.
- Zoom con pellizco, enfoque al tocar, flash/linterna, temporizador (3 s / 10 s), cuadrícula, cámara frontal y calidad de video HD / Full HD / 4K.
- Las capturas se guardan en `Pictures/StampCam` y `Movies/StampCam`; no pide permisos de almacenamiento.

## Compilar el APK con GitHub Actions

1. Crea un repositorio en GitHub y sube todo el contenido de esta carpeta.
2. Entra a **Actions → Build APK**. Se ejecuta solo con cada *push*, o con **Run workflow**.
3. Al terminar, descarga el artefacto **StampCam-release** (o **StampCam-debug**), descomprímelo e instala el `.apk`. En el teléfono tendrás que permitir "instalar apps desconocidas".
4. Para publicar una versión descargable desde la pestaña **Releases**:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

> Sin llave propia, el APK *release* se firma con la llave de depuración: se instala sin problema, pero no sirve para Google Play.

### Firmar con tu propia llave (opcional)

Crea la llave una vez:

```bash
keytool -genkeypair -v -keystore release.jks -alias stampcam -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks     # copia el resultado
```

En **Settings → Secrets and variables → Actions** agrega:

| Secreto | Valor |
|---|---|
| `KEYSTORE_BASE64` | el texto base64 de `release.jks` |
| `KEYSTORE_PASSWORD` | contraseña del almacén |
| `KEY_ALIAS` | `stampcam` |
| `KEY_PASSWORD` | contraseña de la llave |

Guarda `release.jks` en un lugar seguro: con la misma llave podrás actualizar la app sin desinstalarla.

## Más tipografías

La pestaña **Fuente** lee automáticamente cada archivo `.ttf` / `.otf` de `app/src/main/assets/fonts/`.

- El workflow ejecuta `scripts/download-fonts.sh`, que intenta bajar ~29 fuentes abiertas de Google Fonts (Orbitron, Press Start 2P, VT323, Bebas Neue, Pacifico, Special Elite…). Si alguna descarga falla se omite y el APK compila igual.
- Para agregar las tuyas, copia los archivos a esa carpeta y vuelve a compilar.
- Esas fuentes usan licencia OFL o Apache 2.0; si distribuyes el APK, conserva sus avisos de licencia.

## Estructura

```
app/src/main/java/com/stampcam/app/
├── MainActivity.kt          permisos y arranque
├── stamp/
│   ├── StampModels.kt       ajustes, fuentes, colores, degradados y estilos
│   ├── StampRenderer.kt     dibuja el sello (foto, video y vista previa usan lo mismo)
│   └── StampStore.kt        recuerda tu configuración
├── camera/
│   ├── CameraEngine.kt      CameraX: foto estampada y video con OverlayEffect
│   └── MediaLoader.kt       miniatura de la última captura
└── ui/                      Compose: visor, controles y panel de estilos
```

## Detalles técnicos

- `minSdk 29` (Android 10), `targetSdk 35`, CameraX 1.4.1, Compose BOM 2024.10.01.
- **Foto**: se decodifica el JPEG, se endereza, se dibuja el sello sobre los píxeles y se guarda en JPEG calidad 95 (máx. ~12 MP).
- **Video**: el sello se mezcla en cada fotograma con `OverlayEffect` de CameraX; respeta recorte, rotación y espejo del fotograma.
- La interfaz es vertical, pero la foto y el video salen en la orientación en que sostengas el teléfono.

## Si la compilación falla

Abre el paso **Compilar** del workflow, copia solo las líneas que empiezan con `e:` y pásalo para corregirlo. El código se escribió sin poder compilarlo en el entorno de creación, así que es posible que la primera ejecución pida un ajuste menor.
