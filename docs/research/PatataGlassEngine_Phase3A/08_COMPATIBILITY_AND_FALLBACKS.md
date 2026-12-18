# 08 — Compatibilidad y Fallbacks

| Escenario / API | `FULL` | `FROST` | `TINT` |
|---|---|---|---|
| **API 33–37 (S20 FE, Tab S10 FE)** | `TIER_2_AGSL_LIQUID` (Captura + Blur + AGSL) | `TIER_1_GPU_FROST` (Captura + Blur GPU, sin `LiquidGlassEffect`) | `TIER_0_TINT` (Sin captura, sin blur, `NinePatchDrawable`) |
| **API 31–32 (Android 12/12L)** | Fallback a `TIER_1_GPU_FROST` (Blur `6dp` + `SaturationX3`, sin AGSL) | `TIER_1_GPU_FROST` | `TIER_0_TINT` |
| **API 23–30 (Android 6–11)** | Fallback a `TIER_0_TINT` | Fallback a `TIER_0_TINT` | `TIER_0_TINT` |
| **Canvas Software** | Fallback automático a `drawSource` / `BlurredBackgroundSourceColor` | Fallback automático a `drawSource` | `TIER_0_TINT` |

- `PatataConfig.isLiquidGlassSupported()` conserva `SDK_INT >= S` (API 31+).
- Seleccionar `TINT` no apaga `LiteMode.FLAG_CHAT_BLUR` para no afectar funciones ajenas a `PatataGlassEngine`.
