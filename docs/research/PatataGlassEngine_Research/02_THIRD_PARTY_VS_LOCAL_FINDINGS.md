# 02 — Verificación de Capacidades: Qué Existe Realmente en PatataGram

Este documento contrasta lo que existe verificado en el código fuente actual de PatataGram frente a las capacidades necesarias para un motor Liquid Glass completo (`PatataGlassEngine`).

---

## 1. Matriz de Capacidades Verificadas

| Capacidad | Estado Real | Evidencia en Código | Nivel de Confianza |
|---|---|---|---|
| Captura parcial de listas/vistas (`IBlur3Capture`) | **Existe y en producción** | `IBlur3Capture.java`, `ViewGroupPartRenderer.java`, `DialogsActivity.java`, `ChatActivity.java` | `VERIFICADO` |
| Hashing incremental para evitar re-grabar `RenderNode` | **Existe** | `IBlur3Hash.java`, `Blur3HashImpl.java`, `RenderNodeWithHash.java` | `VERIFICADO` |
| Downsampling + supresión de parpadeo en scroll | **Existe (API 31+)** | `DownscaleScrollableNoiseSuppressor.java` (`k=1`, `allowNoiseSuppress`, `onScrolled`) | `VERIFICADO` |
| Doble salida Glass (blur suave + saturación x3) vs Frosted | **Existe (API 31+)** | `DownscaleScrollableNoiseSuppressor.java:409-446` (`DRAW_GLASS`, `DRAW_FROSTED_GLASS`) | `VERIFICADO` |
| Refracción física en bordes mediante AGSL | **Existe (API 33+)** | `LiquidGlassEffect.java`, `res/raw/liquid_glass_shader.agsl` | `VERIFICADO` |
| Tinte y bordes especulares top/bottom + sombra | **Existe** | `BlurredBackgroundDrawable.java`, `BlurredBackgroundDrawableRenderNode.java`, `BlurredBackgroundProviderImpl.java` | `VERIFICADO` |
| Degradado de desvanecimiento en bordes (`fadeView`) | **Existe** | `BlurredBackgroundWithFadeDrawable.java` | `VERIFICADO` |
| Fallbacks para API < 31 y Canvas software | **Existen** | `BlurredBackgroundSourceColor`, `BlurredBackgroundSourceBitmap`, `NinePatchBuilder` | `VERIFICADO` |
| Seguimiento automático de posición de vistas | **Existe** | `ViewPositionWatcher.java` y `GlassEngine.java` | `VERIFICADO` |
| Fusión de rectángulos visibles cercanos (`GlassPositionsMerger`) | **Existe** | `GlassPositionsArray.java`, `GlassPositionsMerger.java` | `VERIFICADO` |
| Preferencia propia de PatataGram + sync con `LiteMode` | **Existe** | `PatataConfig.java:706-752`, `LiteMode.java:44,111,172`, `PatataSettingsActivity.java:411-418,775-810` | `VERIFICADO` |
| Lente interactiva animada entre pestañas (`GlassTabsView`) | **Parcial / Incompleta** | `GlassTabsView.java:41-65` define `lensBounds`/`lensPaint` sin `onDraw` propio conectado a shader | `VERIFICADO` |
| Aberración cromática / dispersión RGB en shader | **No existe** | `liquid_glass_shader.agsl:45` evalúa `img.eval(uv)` una sola vez | `VERIFICADO` |
| Iluminación especular direccional dinámica / Fresnel en AGSL | **No existe** | `liquid_glass_shader.agsl:25-46` solo hace refracción + `srcOver(foreground_color_premultiplied, ...)` | `VERIFICADO` |
| Blur unificado en `ActionBarPopupWindow` / `BottomSheet` / `AlertDialog` | **Parcial / Legacy** | `AlertDialog.java` y `ScrimOptions` usan `AndroidUtilities.makeGlobalBlurBitmap` (stackBlur Bitmap) | `VERIFICADO` |
| Adopción uniforme de `GlassEngine` en todas las pantallas | **Parcial** | `BaseFragment` instancia `glassEngine`, pero `DialogsActivity` y `ChatActivity` no lo usan todavía | `VERIFICADO` |

---

## 2. Otros Shaders AGSL en el Repositorio (`VERIFICADO`)

Además de `liquid_glass_shader.agsl`, existen otros 3 shaders AGSL en `TMessagesProj/src/main/res/raw/`:
- `superripple_effect.agsl`
- `wallpaper_neg_intensity.agsl`
- `wallpaper_pos_intensity.agsl`

Esto confirma que el proyecto ya compila y empaqueta recursos `.agsl` sin fricción en el pipeline de recursos Android.
