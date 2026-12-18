# 09 — Matriz de Fallbacks y Versiones Android (API 23–36)

`VERIFICADO` Basado en `TMessagesProj/build.gradle` (`minSdkVersion 23`, `targetSdkVersion 36`) y las guardas `Build.VERSION.SDK_INT` en `blur3`, `PatataConfig` y `SharedConfig`.

---

## 1. Comportamiento por Nivel de API

| Nivel de API | `PatataConfig.isLiquidGlassSupported()` | `DownscaleScrollableNoiseSuppressor` | `BlurredBackgroundDrawableRenderNode` | `LiquidGlassEffect` (AGSL) | Resultado Visual Real |
|---|---|---|---|---|---|
| **API 23–28** (Android 6–9) | `false` | No disponible (`< S`) | No disponible (`< Q`) | No disponible | `BlurredBackgroundSourceColor` / `BlurredBackgroundSourceBitmap` vía `NinePatchDrawable` o `BitmapShader` (`BlurredBackgroundDrawableSource`). |
| **API 29–30** (Android 10–11) | `false` | No disponible (`< S`) | Disponible (`@RequiresApi(Q)`), pero `source` suele ser Color/Bitmap porque `NoiseSuppressor` exige `S` | No disponible | `RenderNode` para clip/stroke/color, pero sin blur dinámico de listas en `blur3`. |
| **API 31–32** (Android 12–12L) | `true` (`>= S`) | Disponible (`@RequiresApi(S)`) | Disponible | **NO disponible** (`< 33`) | Blur GPU 6dp + saturación x3 (`renderNodesForGlass`) + tint + strokes, **sin refracción AGSL en bordes**. |
| **API 33–36** (Android 13–16) | `true` (`>= S`) | Disponible | Disponible | **Disponible** (`@RequiresApi(33)`) | Pipeline completo: blur GPU + saturación x3 + refracción AGSL (`liquid_glass_shader.agsl`) + strokes + sombra. |

---

## 2. Condiciones de Fallback Adicionales (`VERIFICADO`)

1. **`!canvas.isHardwareAccelerated()`:**
   - `BlurredBackgroundDrawableRenderNode.draw(...)` (`línea 175`) y `BlurredBackgroundSourceRenderNode.draw(...)` (`línea 117`) detectan canvas software y caen a `drawSource(canvas, source)` / `fallbackSource.draw(...)`.
2. **`!SharedConfig.chatBlurEnabled()`:**
   - En `SharedConfig.java:1734-1743`: `canBlurChat()` devuelve `true` si `PatataConfig.isLiquidGlassEnabled() && SDK_INT >= S`, o si `devicePerformanceClass >= PERFORMANCE_CLASS_AVERAGE` (en API 31+) / `HIGH` (en API < 31).
   - Si `chatBlurEnabled()` es `false`, `DialogsActivity` y `ChatActivity` usan `BlurredBackgroundSourceColor` o `navbarContentSourceWallpaper` sin `DownscaleScrollableNoiseSuppressor`.
3. **Observación en `LiteModeSettingsActivity.java:630`:**
   - El propio código de Telegram comprueba `if (Build.VERSION.SDK_INT < 33 && (flags & LiteMode.FLAG_LIQUID_GLASS) > 0)` (aviso específico para < Android 13), mientras que `PatataConfig.isLiquidGlassSupported()` habilita la opción desde API 31 (`S`). Esta diferencia debe documentarse y aclararse en `PatataGlassEngine` separando **Tier Glass Blur (API 31+)** de **Tier Refractive AGSL (API 33+)**.
