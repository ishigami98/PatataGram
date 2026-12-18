# 00 — Phase 1 Executive Summary: Validación Forense

**Proyecto:** PatataGram (fork de Telegram Android 13.0.2)  
**Rama:** `yulexgram-dev` | **Commit de referencia:** `916ae722a6caa9b792cc1afa0decb43d64216cc3`  
**Naturaleza:** Auditoría forense de solo lectura (sin compilación ni edición de código productivo).

---

## 1. Veredicto de Validación de los Hallazgos de Fase 0

La validación forense profunda ha separado los **bugs reales confirmados** de las **hipótesis falsas o inocuas**:

| Hallazgo de Fase 0 | Veredicto Forense | Severidad | Certeza | Resumen Técnico |
|---|---|---|---|---|
| **H1:** `BlurredBackgroundSourceBitmap.beginRecording` (dimensiones) | **BUG CONFIRMADO** | **P1** | `VERIFICADO` | Calcula `bitmapHeight = Math.round(width / scale)` usando `width` en lugar de `height`, y compara `bitmapInternal.getWidth() != bitmapHeight`. En `WallpaperBitmapProvider.java:58` (`120x160`) crea un bitmap cuadrado `120x120` y deforma el eje Y por `1.333x`. |
| **H2:** `BlurredBackgroundSourceBitmap.draw` (`matrixForDraw` vs `bitmapMatrix`) | **DEUDA TÉCNICA / HIPÓTESIS INVERTIDA** | **P3** | `VERIFICADO` | `matrixForDraw` es código muerto: en `draw(canvas, left, top, right, bottom)`, `canvas` ya está en coordenadas de fuente/padre (`drawRect(left, top, right, bottom)`), por lo que `bitmapMatrix` **es correcta** y aplicar `matrixForDraw` (`+left, +top`) **rompería** la alineación del wallpaper. |
| **H3:** `BlurredBackgroundDrawableRenderNode.updateDisplayList` (`c.save()` sin `c.restore()`) | **DEUDA TÉCNICA SIN BUG FUNCIONAL** | **P3** | `VERIFICADO` | `c.save()` en línea 132 es redundante e innecesario, pero **inocuo**: `renderNodeFill.endRecording()` descarta la pila de estados de la grabación actual y no contamina grabaciones futuras. |
| **H4:** `GlassEngine.viewPositionStates` (referencias fuertes sin desregistro) | **FUGA POTENCIAL / ACUMULACIÓN CONDICIONAL CONFIRMADA** | **P1** | `VERIFICADO` | No hay fuga global tras destruir un `BaseFragment` (porque `glassEngine` muere con el fragmento), pero en vistas de ciclo largo (`EmojiView` si se reinyecta `setBlurredBackgroundDrawableFactory`) o pantallas futuras con celdas recicladas, `viewPositionStates` acumula referencias fuertes indefinidamente sin `unregister` ni limpieza en `detach`. |
| **H5:** `k = 1` en `DownscaleScrollableNoiseSuppressor` con Liquid Glass | **COSTE REAL PARCIAL VERIFICADO** | **P2** | `VERIFICADO` | Captura a resolución 1:1 antes de reducir a `1/4` (`glass`) y `1/8` (`blur`). Reducir a `k = 2` reduce el área de captura inicial en 75% (teórico), pero el `RenderEffect` de blur sobre `renderNodeDownsampled` ya opera a `1/4` o `1/8`, por lo que `k = 2` no reduce 4x el coste total del pipeline. |
| **H6:** `LiquidGlassEffect.update()` recrea `RenderEffect` | **COMPORTAMIENTO ESPERADO POR API, OPTIMIZABLE** | **P2** | `VERIFICADO` | `RenderEffect.createRuntimeShaderEffect(shader, "img")` se recrea solo si algún uniform cambia `> 0.1f` o cambia `foregroundColor`. En Android 13+, `setRenderEffect` es necesario para que HWUI invalide el `RenderNode` al mutar `RuntimeShader`, aunque no implica necesariamente recompilar el programa GLSL/SPIR-V (`NO VERIFICABLE` sin profiler). |
| **H7:** `allowNoiseSuppress = false` por defecto | **DECISIÓN INTENCIONAL CON COMPROMISO** | **P2** | `VERIFICADO` | Solo `PremiumPreviewFragment` usa `allowNoiseSuppress = true` (`k = 1` + traslación subpíxel en `onScrolled`). Activarlo globalmente obliga a `k = 1` incluso sin Liquid Glass (64x más píxeles de captura inicial frente a `k = 8`). |

---

## 2. Prioridad Recomendada para Fase 2 (Correcciones)

1. **P1 (`H1`):** Corregir `BlurredBackgroundSourceBitmap.beginRecording` (dimensiones y comparación).
2. **P1 (`H4`):** Dotar a `GlassEngine` de desregistro explícito, limpieza en `detach` (`OnAttachStateChangeListener` / `WeakReference`) y registro idempotente, más `setRoot(null)` en `BaseFragment.onFragmentDestroy()`.
3. **P2 (`H5` / `H7`):** Introducir soporte configurable de `k` (`1` vs `2`) y política selectiva de `allowNoiseSuppress` antes de expandir `PatataGlassEngine`.
4. **P3 (`H2` / `H3`):** Limpiar código muerto (`matrixForDraw` en `BlurredBackgroundSourceBitmap`, `c.save()` redundante en `BlurredBackgroundDrawableRenderNode`) únicamente como limpieza segura, sin cambiar la semántica de coordenadas.
