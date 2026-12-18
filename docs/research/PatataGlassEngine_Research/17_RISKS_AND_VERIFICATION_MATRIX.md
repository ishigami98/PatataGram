# 17 — Riesgos Técnicos y Matriz de Verificación

---

## 1. Riesgos Técnicos Principales

| ID | Riesgo | Impacto | Mitigación |
|---|---|---|---|
| **R1** | Recreación frecuente de `RenderEffect.createRuntimeShaderEffect` durante animaciones de tamaño | Frame drops en GPU Adreno/Mali al animar `ActionBar` o `MainTabs` | Mantener umbral de delta (`> 0.1f`), evitar animar `bounds` por píxel fraccionario innecesario y medir con `dumpsys gfxinfo`. |
| **R2** | Captura 1:1 (`k = 1`) en modo Liquid Glass sobre pantallas complejas (`ChatActivity` con stickers/video) | Mayor tiempo de `RenderNode.beginRecording` y consumo de ancho de banda GPU | Parametrizar `k` por `DevicePerformanceClass` y perfil de usuario (`PatataGlassProfile`). |
| **R3** | Diferencia API 31–32 vs API 33+ | Expectativa incorrecta de refracción en Android 12 | Documentar e informar en UI: Blur GPU (API 31+), Refracción AGSL (API 33+). |
| **R4** | Legibilidad en temas claros / `Cotton Candy` / `Material You` | Texto o iconos con bajo contraste sobre fondos muy coloridos | Ajustar `tintAlpha` y `solveSrcColor` por tema; respetar modo ahorro/contraste. |
| **R5** | Fugas en `GlassEngine.viewPositionStates` si se migran vistas recicladas o sheets frecuentes | Retención de `View` y `Drawable` tras cerrar sheets | Implementar `WeakReference` + `OnAttachStateChangeListener` antes de migrar más consumidores. |

---

## 2. Matriz de Verificación (Para Fases de Implementación)

Las métricas de rendimiento en tiempo de ejecución son `NO VERIFICABLE` en Fase 0 (auditoría estática). Para Fase 1+ se deberá validar en dispositivo físico:

1. **Compatibilidad por API:** Android 10/11 (Fallback Color/Bitmap), Android 12 (Blur GPU sin AGSL), Android 13–16 (AGSL completo).
2. **Pantallas críticas:** `DialogsActivity` (scroll rápido + búsqueda + historias/archivados), `MainTabsActivity` (cambio de pestañas), `ChatActivity` (wallpaper animado + teclado + botones flotantes + `ActionBar` glass), `PatataSettingsActivity` (toggle on/off en vivo).
3. **Temas:** Follow System (Light/Dark), Twilight, Cotton Candy, Material You.
4. **Telemetría de verificación:** `adb shell dumpsys gfxinfo org.telegram.messenger.patatagram framestats` (< 16.6ms en 60Hz / < 8.3ms en 120Hz en percentil 95) y inspección de heap para verificar ausencia de leaks tras abrir/cerrar `ChatActivity` y `EmojiView`.
