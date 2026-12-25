# StampCam

Cámara para Android que **graba video y toma fotos con la fecha y la hora incrustadas** en la esquina que elijas, con muchos estilos de tipografía y color. Hecha con Kotlin, Jetpack Compose y CameraX.

## Qué hace

- **Foto y video** con la fecha, la hora y tu logo pintados dentro de la imagen.
- **35 estilos listos** y personalización total: 6 posiciones para la fecha, 32 colores, 13 degradados, sombra, contorno, resplandor y fondo.
- **Unas 60 tipografías** (del sistema y de Google Fonts), la mayoría gruesas y vistosas, más dos de 7 segmentos (*Digital* y *LCD*).
- **Tu logo en PNG**: se recorta solo, con posición (9 zonas), tamaño, opacidad y sombra.
- **Visor de capturas**: toca la miniatura para deslizar entre fotos y videos, hacer zoom, reproducir, compartir o borrar.
- **Grabación con la pantalla apagada**: bloquea el teléfono y sigue grabando (verás una notificación con el botón *Detener*). También hay un modo de *pantalla negra*.
- **Sonido de captura y video** que se puede desactivar.
- Zoom con pellizco, enfoque al tocar, flash/linterna, temporizador, cuadrícula, cámara frontal y video HD / Full HD / 4K.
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

> Sin llave propia, los APK se firman con la llave fija `app/debug.keystore` incluida en el proyecto, para que cada versión nueva se instale encima de la anterior. Sirve para uso personal; para Google Play usa tu propia llave (abajo).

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

## Más tipografías y logos

La pestaña **Fuente** lee cada archivo `.ttf` / `.otf` de `app/src/main/assets/fonts/`.

- El workflow ejecuta `scripts/download-fonts.sh`, que descarga 40 fuentes de Google Fonts. Si alguna falla se omite y el APK compila igual.
- Para agregar las tuyas, copia los archivos a esa carpeta y vuelve a compilar.
- Las fuentes usan licencia OFL o Apache 2.0; si distribuyes el APK, conserva sus avisos.

Los PNG de `app/src/main/assets/logos/` aparecen precargados en la pestaña **Logo**. Desde la app puedes añadir más.

## Estructura

```
app/src/main/java/com/stampcam/app/
├── MainActivity.kt          permisos y arranque
├── StampCamApp.kt           cámara única que sobrevive a la pantalla apagada
├── stamp/
│   ├── StampModels.kt       ajustes, fuentes, colores, degradados y estilos
│   ├── StampRenderer.kt     dibuja el sello (foto, video y vista previa usan lo mismo)
│   ├── StampStore.kt        recuerda tu configuración
│   └── LogoStore.kt         tus logos PNG
├── camera/
│   ├── CameraEngine.kt      CameraX: foto estampada y video con OverlayEffect
│   ├── RecordingService.kt  mantiene la grabación con la pantalla apagada
│   └── MediaLoader.kt       lista las capturas para el visor
└── ui/                      Compose: visor, controles y panel de estilos
```

## Detalles técnicos

- `minSdk 29` (Android 10), `targetSdk 35`, CameraX 1.4.1, Compose BOM 2024.10.01.
- **Foto**: se decodifica el JPEG, se endereza, se dibuja el sello sobre los píxeles y se guarda en JPEG calidad 95 (máx. ~12 MP).
- **Video**: el sello se mezcla en cada fotograma con `OverlayEffect` de CameraX; respeta recorte, rotación y espejo del fotograma.
- La interfaz es vertical, pero la foto y el video salen en la orientación en que sostengas el teléfono.

## Si la grabación se corta con la pantalla apagada

Algunos fabricantes (Xiaomi, Huawei, Oppo, Realme…) cierran las apps en segundo plano para ahorrar batería. En **Ajustes del teléfono → Apps → StampCam → Batería** elige *Sin restricciones*, o usa el modo de *pantalla negra*.

## Si la compilación falla

Abre el paso **Compilar** del workflow, copia solo las líneas que empiezan con `e:` y pásalo para corregirlo. El código se escribió sin poder compilarlo en el entorno de creación, así que es posible que la primera ejecución pida un ajuste menor.
