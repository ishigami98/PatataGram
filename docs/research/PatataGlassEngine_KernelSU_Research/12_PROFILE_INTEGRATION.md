# 12 — Integración con los Tres Perfiles Existentes

Todas las mejoras visuales inspiradas en esta investigación deben respetar estrictamente `PatataGlassConfig` (`FULL`, `FROST`, `TINT`):

| Capacidad | `FULL` (API 33+) | `FULL` (Fallback API 31–32) | `FROST` | `TINT` |
|---|---|---|---|---|
| **Captura de fondo** | Activa (`PatataCapturePolicy`) | Activa | Activa (`k=4`/`2`/`8`) | **Desactivada** |
| **Lente móvil (`GlassTabsView`)** | Refracción AGSL + Rim + `InnerShadow` + `SpringAnimation` | Blur GPU + `SpringAnimation` + `InnerShadow` (sin AGSL) | Píldora esmerilada + `SpringAnimation` (sin AGSL) | Píldora translúcida ligera + `SpringAnimation` (sin captura/blur/shader) |
| **Vibrancy / Saturación** | `SaturationX3` existente | `SaturationX3` existente | `SaturationX3` existente | No |
| **Dispersión RGB** | Opcional (gama alta / toggle) | No | No | No |

- **Regla de aislamiento:** Ninguna superficie en `FROST` o `TINT` debe instanciar `LiquidGlassEffect`, `RuntimeShader` ni `RenderNode` de `InnerShadow` costoso.
