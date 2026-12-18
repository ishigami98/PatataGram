# 12 — Hoja de Ruta de Implementación (Post-Fase 2B)

Cada etapa requiere autorización explícita del usuario y compilación/validación manual entre fases.

```mermaid
flowchart LR
    F3A["Fase 3A\nConfig + 3 Perfiles\n(PatataGlassConfig + Settings)"] --> F3B["Fase 3B\nCaptura Adaptativa k\n+ LiquidGlassEffect Opt"]
    F3B --> F3C["Fase 3C\nShader AGSL v2\n(clamp, Fresnel, Specular)"]
    F3C --> F3D["Fase 3D\nSnapshotBackdrop + Unificación\nGlassEngine"]
```

- **Fase 3A — Infraestructura de Perfiles (`PatataGlassConfig`, `PatataGlassProfile`, `PatataGlassQualityTier`):**
  - Persistencia retrocompatible (`KEY_GLASS_PROFILE`) y selector `FULL / FROST / TINT` en `PatataSettingsActivity`.
  - Conectar `FROST` (sin `LiquidGlassEffect`, usando `DRAW_FROSTED_GLASS`) y `TINT` (`BlurredBackgroundSourceColor`).
- **Fase 3B — Captura Adaptativa y Optimización `RenderEffect`:**
  - Parametrizar `k` (`1`, `2`, `4`) en `DownscaleScrollableNoiseSuppressor` conservando `allowNoiseSuppress` selectivo.
  - Implementar dirty tracking granular en `LiquidGlassEffect.java` y `c.restore()` en `BlurredBackgroundDrawableRenderNode.java:132`.
- **Fase 3C — Shader AGSL v2 (`liquid_glass_shader.agsl`):**
  - Añadir `clamp(uv, ...)`, Fresnel rim, specular direccional y dispersión RGB opcional tras pruebas físicas en S20 FE y Tab S10 FE.
- **Fase 3D — `SnapshotBackdrop` y Unificación Incremental:**
  - Migrar popups clave (`ItemOptions`, `ScrimOptions`) a `SnapshotBackdrop` y continuar la unificación de `GlassEngine` (`MainTabsActivity`, `DialogsActivity`, `ChatActivity`).
