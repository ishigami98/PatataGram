# 04 — Inventario Detallado de Componentes Core (`blur3` y `glass`)

Todos los archivos fueron verificados en `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/` y `TMessagesProj/src/main/java/org/telegram/utils/glass/`.

---

## 1. Paquete `org.telegram.ui.Components.blur3` (27 clases)

### Núcleo de Renderizado y Caching
- **`DownscaleScrollableNoiseSuppressor.java`** (531 líneas, `@RequiresApi(S)`): Pipeline principal de downsampling, blur GPU, saturación y compensación de scroll subpíxel (`allowNoiseSuppress`).
- **`LiquidGlassEffect.java`** (102 líneas, `@RequiresApi(33)`): Envoltorio Java de `RuntimeShader` + `RenderEffect.createRuntimeShaderEffect` sobre un `RenderNode`.
- **`Blur3HashImpl.java`** (31 líneas): Implementación de `IBlur3Hash` usando `MediaDataController.calcHash(hash, value)`.
- **`RenderNodeWithHash.java`** (66 líneas, `@RequiresApi(Q)`): Wrapper de `RenderNode` que evita re-grabar la display list si tamaño y hash no cambian (`HASH_UNSUPPORTED = -1`).
- **`ViewGroupPartRenderer.java`** (97 líneas): Implementación de `IBlur3Capture` para `ViewGroup` / listas; delega si el `listView` implementa `IBlur3Capture`, o dibuja solo los hijos que intersectan `position`.
- **`BlurredBackgroundDrawableViewFactory.java`** (134 líneas): Fábrica que crea `BlurredBackgroundDrawable`, activa `setLiquidGlassEffectAllowed()` en API 33+, configura `outset`, registra en `GlassEngine` y suscribe `ViewPositionWatcher`.
- **`BlurredBackgroundWithFadeDrawable.java`** (261 líneas): Drawable con máscara `DST_IN` lineal vertical para desvanecer bordes (usado en `MainTabsActivity.fadeView`, etc.), con rutas rápidas para `BlurredBackgroundSourceColor` y `BlurredBackgroundSourceBitmap`.
- **`StrokeDrawable.java`** (104 líneas): Drawable ligero para bordes top/bottom y relleno circular/redondeado sin blur.

### Subpaquete `capture`
- **`IBlur3Capture.java`** (12 líneas): Interfaz `capture(Canvas, RectF)` y `captureCalculateHash(IBlur3Hash, RectF)`.
- **`IBlur3Hash.java`** (38 líneas): Builder de hash (`long`, `float`, `boolean`, `View.getUniqueDrawingId()`, `ColorMatrix`).

### Subpaquete `drawable`
- **`BlurredBackgroundDrawable.java`** (876 líneas): Clase base abstracta. Gestiona `Props` (`radii`, `shaderRadii`, `padding`, `liquidThickness`, `liquidIntensity = 0.75f`, `liquidIndex = 1.5f`, `strokeWidthTop/Bottom`), `Outline`, cálculo de `strokePathTop/Bottom`, sombras, fallback `drawSourceColor` (vía `NinePatchDrawable`), `drawSourceBitmap` y `drawSourceAny`.
- **`BlurredBackgroundDrawableRenderNode.java`** (222 líneas, `@RequiresApi(Q)`): Subclase acelerada por `RenderNode` (`renderNode` + `renderNodeFill`). Integra `LiquidGlassEffect` en `renderNodeFill` y dibuja `strokeColorTop/Bottom` y `paintShadow` fuera/sobre el nodo.
- **`BlurredBackgroundDrawableSource.java`** (26 líneas): Subclase simple que delega `draw(Canvas)` a `BlurredBackgroundDrawable.drawSource(canvas, source)`.

### Subpaquete `drawable.color` y `impl`
- **`BlurredBackgroundColorProvider.java`** (10 líneas): Interfaz con `getShadowColor()`, `getBackgroundColor()`, `getStrokeColorTop()`, `getStrokeColorBottom()`.
- **`BlurredBackgroundProvider.java`** (17 líneas): Extiende `BlurredBackgroundColorProvider` añadiendo `getStrokeWidthTop/Bottom()` y `getShadowRadius/Dx/Dy()`.
- **`BlurredBackgroundColorProviderThemed.java`** (74 líneas): Proveedor ligado a un `Theme.key_*`; calcula alfa `0.85f` si `FLAG_LIQUID_GLASS` está activo o `0.76f` si no.
- **`BlurredBackgroundProviderBuilder.java`** (141 líneas): Builder fluido con soporte light/dark automático (`isDark()`).
- **`BlurredBackgroundProviderImpl.java`** (354 líneas): Presets oficiales (`mainTabs`, `topPanel`, `tabsPanelNoShadow`, `emojiViewButton`, `counterMini`, `messageMenuBackground`, etc.).

### Subpaquete `source`
- **`BlurredBackgroundSource.java`** (14 líneas): Interfaz base (`createDrawable()`, `draw(...)`, `dispatchOnDrawablesRelativePositionChange()`).
- **`BlurredBackgroundSourceRenderNode.java`** (197 líneas, `@RequiresApi(Q)`): Fuente basada en `RenderNode` o `DownscaleScrollableNoiseSuppressor.drawInline`, con `underSource` y `fallbackSource`.
- **`BlurredBackgroundSourceBitmap.java`** (160 líneas): Fuente basada en `BitmapShader`, usada para wallpapers y fallbacks. *(Contiene bugs en `beginRecording` y `draw`, ver Doc 12)*.
- **`BlurredBackgroundSourceColor.java`** (29 líneas): Fuente de color sólido.
- **`BlurredBackgroundSourceWrapped.java`** (31 líneas): Wrapper delegador intercambiable (útil para cambiar entre wallpaper dinámico y color sin recrear drawables).

### Subpaquete `utils`
- **`Blur3Utils.java`** (122 líneas): Helpers `checkBitmapSourceMatrixScale`, `captureRelativeParent`, `wrapCenteredDrawable`.
- **`BitmapChangeTracker.java`** (59 líneas): Detecta cambios en `Bitmap` mediante `WeakReference<Bitmap>` y `bitmap.getGenerationId()`.
- **`BitmapMemoizedMetadata.java`** (28 líneas): Memoiza metadatos derivados de un `Bitmap` usando `BitmapChangeTracker`.
- **`NinePatchBuilder.java`**: Constructor de `NinePatchDrawable` cacheable para sombras y bordes en el fallback de `BlurredBackgroundSourceColor`.

---

## 2. Paquete `org.telegram.utils.glass` (3 clases)

- **`GlassEngine.java`** (340 líneas): Coordinador central basado en `ViewOnPostDrawListener`. Rastrea visibilidad y bounds de drawables registrados, scroll de `RecyclerListView` / `ViewPager`, cambios de color en `BlurredBackgroundSourceColor`, y fusiona rectángulos mediante `GlassPositionsMerger`.
- **`GlassPositionsArray.java`** (181 líneas): Contenedor reutilizable sin asignaciones (`zero-allocation` tras crecer) de `RectF` con `outset`, `clip` y `removeUnordered`.
- **`GlassPositionsMerger.java`** (217 líneas): Fusión de rectángulos con tolerancias configurables (`epsX`, `epsY`) y ordenación por `top` y `left`.
