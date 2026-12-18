# PatataGram — Refinamiento Visual del Encabezado, Superficies y Editor de Fondos

## 1. Integración del encabezado superior con el fondo global (`DialogsActivity`)

- **Causa:** `DialogsActivity.ContentView.dispatchDraw` invocaba `drawBlurRect(canvas, 0, blurBounds, actionBarDefaultPaint, true)` antes de `super.dispatchDraw(canvas)` (pintando un rectángulo opaco o semitransparente al 70%–85% sobre el fondo global) y `drawHeaderShadow` dibujaba la sombra divisoria debajo del `ActionBar`.
- **Solución:** En `DialogsActivity.java`, cuando `!isArchive() && !isCommunity() && PatataHomeWallpaperManager.getInstance().isWallpaperActive() && progressToActionMode == 0 && searchAnimationProgress == 0`, se omite `drawBlurRect` y `drawHeaderShadow`. De este modo el fondo global dibujado en `ContentView.onDraw` continúa sin cortes hasta el borde superior de la pantalla, manteniendo intactos búsqueda, filtros, barra flotante Liquid Glass, `iBlur3SourceGlass` y los iconos/contraste de la barra de estado.

## 2. Eliminación de paneles Liquid Glass y bloques opacos en Contactos y Ajustes

- **Causa:**
  - En `SettingsActivity.java`, `actionBarBackground` construía un `glassHeaderDrawable` mediante `BlurredBackgroundDrawableViewFactory` sobre `iBlur3SourceGlass`.
  - Tanto `ContactsActivity.java` como `SettingsActivity.java` usaban `listView.setSections(...)` con `RecyclerListView::drawBackgroundRect` al `100%` de opacidad (`Theme.key_windowBackgroundWhite`), creando bloques sólidos sobre el fondo global, además de `drawBlurRect` en la cabecera de `ContactsActivity`.
- **Solución:**
  - En `SettingsActivity.java`, se eliminó `glassHeaderDrawable` de `actionBarBackground` y se omitió su dibujo cuando `PatataHomeWallpaperManager.getInstance().isWallpaperActive()` está activo.
  - En `ContactsActivity.java`, se omitió `drawBlurRect` en la cabecera cuando el fondo global está activo.
  - En ambas pantallas (`ContactsActivity.java` y `SettingsActivity.java`), `listView.setSections(...)` utiliza un callback que reduce la opacidad de la superficie de sección a `alpha * 0.20f` cuando el fondo global está activo (superficie plana y ligera que deja ver el fondo global detrás conservando divisores, iconos, textos y selectores) y mantiene `alpha` completo cuando no hay fondo global.
  - Se conservan `iBlur3SourceGlass` y `getGlassSource()` para que la barra flotante `LiquidGlassBar` siga refractando el fondo global sin cambios en shaders ni presets.

## 3. Simplificación del control de brillo en Ajustes del fondo

- **Causa:** `PatataSettingsActivity.java` mostraba el botón adicional `ITEM_HOME_WALLPAPER_DIM` con el porcentaje de oscurecimiento (`PatataConfig.getHomeWallpaperDim() + "%"`) en la pantalla de ajustes, redundante respecto al deslizador `dimSeekBar` ya presente en `PatataWallpaperEditorActivity.java`.
- **Solución:** Se retiró `ITEM_HOME_WALLPAPER_DIM` de `PatataSettingsActivity.java` (constante, fila y `case` en `onClick`), preservando íntegro el control deslizante `dimSeekBar`, el indicador numérico `dimValueText`, la vista previa en tiempo real, Cancelar, Restablecer (`25%`), Aplicar y la persistencia en `PatataConfig` / `PatataHomeWallpaperManager`.

## 4. Validaciones

- `git branch --show-current` → `yulexgram-dev`.
- `git diff --check` → código de salida `0` sin errores de formato ni marcadores de conflicto.
- `Select-String` confirmó la eliminación de `ITEM_HOME_WALLPAPER_DIM` en `PatataSettingsActivity.java`, de `glassHeaderDrawable` en `SettingsActivity.java`, y la permanencia de `dimSeekBar` en `PatataWallpaperEditorActivity.java`.
- Compilación Gradle y pruebas visuales en dispositivo físico (Samsung Galaxy S20 FE): pendientes de ejecución manual por el usuario.
