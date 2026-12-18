# 10 — Evaluación de Riesgos en Dispositivos Reales

**Nota de certeza:** Las especificaciones de hardware indicadas por el usuario se toman como contexto de referencia; el comportamiento exacto en tiempo de ejecución (FPS, temperatura, consumo de batería y driver GPU) es `NO VERIFICABLE` sin pruebas físicas en cada dispositivo.

---

## 1. Samsung Galaxy S20 FE (`SM-G780G`)

- **Perfil:** Snapdragon 865 / Adreno 650 / ARM64 / Android 16 (API 36) / One UI personalizada.
- **Capacidades respecto a `PatataGlassEngine` (`VERIFICADO` por nivel de API):**
  - Android 16 ≥ API 33: soporta `DownscaleScrollableNoiseSuppressor`, `RenderNodeEffects` y `LiquidGlassEffect` (`RuntimeShader` AGSL).
- **Riesgos a vigilar en pruebas físicas:**
  - **Frecuencia de actualización (120 Hz):** El presupuesto de frame es `8.33 ms` en lugar de `16.67 ms`. La captura 1:1 (`k = 1`) en `ChatActivity` con multimedia/stickers + recreación de `RenderEffect` durante animaciones puede acercarse al límite de `8.33 ms`.
  - **Temperatura y throttling:** En sesiones largas de chat con scroll continuo y modo `FULL`, verificar si Adreno 650 eleva temperatura o activa throttling térmico.
  - **One UI / Ahorro de batería:** Verificar comportamiento cuando el sistema reduce tasa de refresco a 60 Hz o activa ahorro energético.

---

## 2. Samsung Galaxy Tab S10 FE (`SM-X520`)

- **Perfil:** Exynos 1580 / Xclipse 540 / ARM64 / Android 17 / One UI 9.0.
- **Capacidades respecto a `PatataGlassEngine`:**
  - Android 17 ≥ API 33: soporta el pipeline completo de `LiquidGlassEffect` (AGSL) y `blur3`.
- **Riesgos específicos a vigilar en pruebas físicas:**
  - **Superficie de pantalla y resolución:** Las regiones glass (ActionBar ancha, barra de pestañas, panel lateral `rightSlidingDialogContainer` en modo tablet dos columnas) cubren un área en píxeles mucho mayor que en teléfono. Con `k = 1`, la captura inicial `SourcePart.renderNode` procesa significativamente más píxeles.
  - **Multi-window / Split-screen / Samsung DeX:** Cambios frecuentes de tamaño de ventana disparan `onMeasure` y `GlassEngine.lastRootWidth/Height`, además de `ViewPositionWatcher` con `multiwindow = true`.
  - **Driver Xclipse 540 (arquitectura AMD RDNA):** Aunque soporta Vulkan/ANGLE/Skia moderno en Android 17, el coste de compilación/actualización de `RuntimeShader` (`LiquidGlassEffect.update`) y `setShadowLayer` debe medirse empíricamente (`NO VERIFICABLE` estáticamente).
  - **Hashing en `TopicsFragment` (`DialogsActivity.java:2724, 2772`):** En tablet de dos columnas, `hash.unsupported()` fuerza re-grabación continua mientras `TopicsFragment` está visible en el panel derecho.

---

## 3. Matriz de Pruebas Físicas Requeridas

1. `adb shell dumpsys gfxinfo org.telegram.messenger.patatagram framestats` en `DialogsActivity` (scroll rápido), `ChatActivity` (wallpaper animado + scroll) y `MainTabsActivity` (cambio de pestañas).
2. Prueba comparativa `k = 1` vs `k = 2` en Tab S10 FE en modo dos columnas y split-screen.
3. Prueba de estabilidad térmica tras 10 minutos de uso continuo en S20 FE y Tab S10 FE.
4. Prueba de legibilidad en modo Claro, Oscuro, Twilight, Cotton Candy y Material You.
