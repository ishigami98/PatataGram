# 14 — Recomendaciones y Secuencia para la Fase 2

---

## 1. Respuestas Directas a las 16 Preguntas de Fase 1

1. **¿Cuántos bugs están realmente confirmados?** **2 bugs confirmados de impacto P1/P2** (`BlurredBackgroundSourceBitmap.beginRecording` y acumulación/ciclo de vida en `GlassEngine`), más **2 deudas técnicas P3** (`matrixForDraw` muerto y `c.save()` redundante).
2. **¿Cuáles de los hallazgos anteriores eran hipótesis incorrectas?** `BlurredBackgroundSourceBitmap.draw` **no** tiene bug por pasar `bitmapMatrix` (pasarle `matrixForDraw` rompería la alineación); y `BlurredBackgroundDrawableRenderNode` línea 132 **no** corrompe grabaciones posteriores por el contrato de `RecordingCanvas`.
3. **¿Qué problemas tienen prioridad?** 1º `PGE-P1-001` (dimensiones Bitmap), 2º `PGE-P1-004` (ciclo de vida `GlassEngine`), 3º `PGE-P1-005/006/007` (parametrización `k`, `LiquidGlassEffect` y `allowNoiseSuppress`).
4. **¿Cómo deben corregirse?** Ver `12_CORRECTION_SPECIFICATION.md`.
5. **¿Qué pruebas verificarán las correcciones?** Ver `13_TESTING_AND_VERIFICATION_PLAN.md`.
6. **¿Existe una fuga real en `GlassEngine`?** **Sí, condicional:** ocurre si se reconfigura `EmojiView` repetidamente o si se migran vistas/celdas recicladas sin `unregisterDrawable`/`destroy()`. No fuga `BaseFragment` entero al cerrar porque `ViewOnPostDrawListener` desengancha en `onViewDetachedFromWindow`.
7. **¿Cómo debe administrarse el ciclo de vida?** Registro idempotente + `unregisterDrawable(View)` + `GlassEngine.destroy()` invocado en `BaseFragment.onFragmentDestroy()`.
8. **¿Qué implica realmente `k = 1`?** Graba `SourcePart.renderNode` a resolución 1:1 antes de escalar 4x4/8x8; cambiar a `k = 2` reduce 75% teórico de píxeles en la captura inicial, pero no en las pasadas de blur posteriores ni en `LiquidGlassEffect`.
9. **¿Es viable una captura adaptativa?** **Sí**, `DownscaleScrollableNoiseSuppressor` ya calcula `scaleRevX = originalWidth * k / downsampledWidth`, permitiendo `k = 2` ajustando `scaleX/Y = 2`.
10. **¿Qué partes del pipeline pueden compartir capturas?** Las vistas estáticas sobre el mismo fondo (`ActionBar` pills, `MainTabsActivity`) mediante `GlassPositionsMerger` y `BlurredBackgroundSourceRenderNode`.
11. **¿Qué mejoras pueden aplicarse a los popups mediante snapshots?** Reemplazar gradualmente `makeGlobalBlurBitmap` (CPU `stackBlurBitmap`) por un `RenderNode` estático capturado una vez al abrir el popup (`SnapshotBackdrop`) + `RenderEffect.createBlurEffect`.
12. **¿Qué problemas tiene la actualización de `RenderEffect`?** Recrea el wrapper `RenderEffect` en cada frame cuando animan `size`/`center`, y el shader no hace `clamp(uv)` explícito en bordes.
13. **¿Cómo debe configurarse `allowNoiseSuppress`?** Política selectiva: `false` por defecto cuando `k > 1`, y `true` solo en `k = 1` sobre listas con texto fino y desplazamiento reportado íntegramente vía `onScrolled`.
14. **¿Cómo podemos unificar la invalidación?** Corrigiendo primero `GlassEngine` (ciclo de vida + invalidación de drawables en `FLAG_INVALIDATED_SCROLL`) y migrando por orden: `MainTabsActivity` → pantallas simples → `DialogsActivity` → `ChatActivity`.
15. **¿Qué riesgos existen en nuestros dispositivos?** En **S20 FE (120Hz)**: presupuesto de `8.33ms` con `k = 1` y temperatura en scroll largo; en **Tab S10 FE**: gran área de pantalla + panel doble con `hash.unsupported()` en `TopicsFragment` + multi-window.
16. **¿Qué debe corregirse antes de diseñar la arquitectura definitiva?** `PGE-P1-001` (`BlurredBackgroundSourceBitmap`) y `PGE-P1-004` (`GlassEngine` lifecycle), además de separar en `PatataConfig` el soporte API 31+ vs API 33+.

---

## 2. Tabla de Prioridades y Secuencia Propuesta para Fase 2

| Orden | Tarea | Prioridad | Alcance |
|---|---|---|---|
| **2.1** | Corregir `BlurredBackgroundSourceBitmap.beginRecording` y limpiar `matrixForDraw` | **P1** | 1 archivo |
| **2.2** | Implementar `unregisterDrawable`, idempotencia y `destroy()` en `GlassEngine` + `BaseFragment` | **P1** | 2 archivos |
| **2.3** | Limpiar `c.save()` → `c.restore()` en `BlurredBackgroundDrawableRenderNode` | **P3** | 1 archivo |
| **2.4** | Añadir `clamp(uv)` en `liquid_glass_shader.agsl` y parametrización de `k` en `DownscaleScrollableNoiseSuppressor` para pruebas A/B en S20 FE y Tab S10 FE | **P2** | 2–3 archivos |
| **2.5** | Pruebas físicas con `dumpsys gfxinfo` antes de migrar `DialogsActivity`/`ChatActivity` a `GlassEngine` | **P2** | Validación en dispositivo |

**Fase 1 completada. Esperando autorización explícita del usuario para iniciar la Fase 2.**
