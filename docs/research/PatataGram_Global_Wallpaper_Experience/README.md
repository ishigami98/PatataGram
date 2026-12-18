# PatataGram — Global Wallpaper Experience & Editor

## 1. Arquitectura General

El sistema de fondo global personalizado permite elegir una imagen y aplicarla de manera coherente en las pantallas principales y en las conversaciones sin fondo personalizado propio, sirviendo además como backdrop para `blur3` y `LiquidGlassBar`.

### Componentes principales

1. **`PatataConfig.java`** (`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`)
   - `HOME_WALLPAPER_MODE_MANUAL = 2`
   - Preferencias persistentes: `KEY_HOME_WALLPAPER_PAN_X`, `KEY_HOME_WALLPAPER_PAN_Y`, `KEY_HOME_WALLPAPER_ZOOM`, `KEY_HOME_WALLPAPER_BLUR`, `KEY_HOME_WALLPAPER_MOTION`.

2. **`PatataHomeWallpaperManager.java`** (`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataHomeWallpaperManager.java`)
   - Caché en memoria (`cachedBitmap` y `blurredBitmap`) con generación asíncrona offline mediante `Utilities.stackBlurBitmap` en `Utilities.globalQueue`.
   - `loadPreviewFromUri(...)` y `commitWallpaper(...)` para flujo de previsualización y guardado atómico.
   - `drawConfiguredBitmap(...)` con soporte de modos Rellenar / Ajustar / Manual, pan, zoom (`0.5x–4.0x`), oscurecimiento (`dimPercent`) y desplazamiento de movimiento (`motionOffsetX`, `motionOffsetY`).
   - `createDrawable(fallbackBgColor, motionHelper)` para integración limpia como `Drawable` en `ChatActivity` y `WallpaperBitmapProvider`.

3. **`PatataWallpaperMotionHelper.java`** (`TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataWallpaperMotionHelper.java`)
   - Animación sutil tipo Lissajous (`dp(6)` máx.) consciente del ciclo de vida (`startIfEnabled()`, `stop()`, `sync(...)`).
   - No depende de giroscopio, no interfiere con gestos táctiles y se detiene automáticamente al pausar o desconectar la vista de la ventana.

4. **`PatataWallpaperEditorActivity.java`** (`TMessagesProj/src/main/java/org/telegram/ui/PatataWallpaperEditorActivity.java`)
   - Editor interactivo a pantalla completa inspirado en Telegram:
     - Vista previa en tiempo real con burbujas de chat simuladas (`WallpaperPreviewCanvas`).
     - Gestos: arrastre con 1 dedo (pan) y pellizco para zoom (`ScaleGestureDetector`).
     - Modos: Rellenar, Ajustar y Manual.
     - Controles en vivo: Desenfoque (`Blur`), Oscurecimiento (`Dim`), interruptor de Movimiento (`Motion`), Restablecer/Centrar, Cancelar y Aplicar.
     - Paneles de control estilizados con `BlurredBackgroundDrawableViewFactory` (Liquid Glass).

5. **`PatataSettingsActivity.java`** (`TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`)
   - Nueva entrada `ITEM_HOME_WALLPAPER_EDIT = 90` y apertura de `PatataWallpaperEditorActivity` desde `onActivityResultFragment` al seleccionar una imagen.
   - Cadenas localizadas en `TMessagesProj/src/main/res/values/strings.xml` y `TMessagesProj/src/main/res/values-es/strings.xml`.

## 2. Propagación Global e Integración con `blur3`

Todas las pantallas principales escuchan `PatataHomeWallpaperManager.Listener`, gestionan `PatataWallpaperMotionHelper` en `onResume`/`onPause`/`onDetachedFromWindow`/`onFragmentDestroy`, dibujan el fondo global y lo registran dentro de `iBlur3SourceGlass` / `iBlur3SourceGlassFrosted` para que la barra flotante y las cabeceras refracten el fondo real:

- `DialogsActivity.java` (lista principal de chats, excluyendo Archivados y Comunidades)
- `ContactsActivity.java`
- `CallLogActivity.java`
- `SettingsActivity.java`
- `ProfileActivity.java`
- `ChatActivity.java`: aplica el fondo global **únicamente** cuando la conversación no tiene fondo ni tema propio (`themeDelegate.getCurrentWallpaper() == null && themeDelegate.getCurrentTheme() == null && themeDelegate.backgroundDrawable == null`), respetando íntegramente los fondos individuales por chat. Además `WallpaperBitmapProvider.updateSourceFromBackgroundViewDrawable` procesa el drawable resultante para colorear barra de estado, barra de navegación y paneles de entrada.

## 3. Estado de Verificación

- **Verificado estáticamente:** rama `yulexgram-dev`, `git diff --check` limpio, referencias e integración verificadas con `Select-String`.
- **Pendiente de compilación y prueba en dispositivo:** compilación manual con Gradle (`assembleAfatDebug` / `assembleAfatRelease`) y pruebas interactivas del editor y propagación visual en dispositivo físico.
