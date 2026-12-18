# 09 — Compatibilidad por API Android y Hardware GPU

`VERIFICADO` según `TMessagesProj/build.gradle` (`minSdkVersion 23`, `targetSdkVersion 36`) y guardas de Android SDK.

---

## 1. Matriz de Resolución de Perfil Efectivo (`resolveEffectiveTier`)

| Capacidad del Dispositivo | Perfil `FULL` seleccionado | Perfil `FROST` seleccionado | Perfil `TINT` seleccionado |
|---|---|---|---|
| **API 33–37** (Android 13–17, ej. **S20 FE**, **Tab S10 FE**) con Hardware Acceleration | **`TIER_2_AGSL_LIQUID`** (Captura + Blur + `RuntimeShader` AGSL) | **`TIER_1_GPU_FROST`** (Captura + Blur GPU sin AGSL) | **`TIER_0_TINT`** (Color + NinePatch) |
| **API 31–32** (Android 12 / 12L) con Hardware Acceleration | **Fallback a `TIER_1_GPU_FROST` con blur suave `6dp` + `SaturationX3`** (sin refracción AGSL) | **`TIER_1_GPU_FROST`** | **`TIER_0_TINT`** |
| **API 23–30** (Android 6–11) sin `RenderEffect` | **Fallback a `TIER_0_TINT`** | **Fallback a `TIER_0_TINT`** | **`TIER_0_TINT`** |
| **Canvas Software** (`!canvas.isHardwareAccelerated()`) | **Fallback dinámico a `TIER_0_TINT` / `drawSource`** | **Fallback dinámico a `TIER_0_TINT` / `drawSource`** | **`TIER_0_TINT`** |

---

## 2. Notas sobre Soporte de `RuntimeShader`

- Aunque `RuntimeShader` y `RenderEffect.createRuntimeShaderEffect` forman parte del SDK público desde API 33 (`TIRAMISU`), en caso de fallo al compilar `new RuntimeShader(code)` (ej. driver gráfico atípico o emulador software), `LiquidGlassEffect` debe capturar `RuntimeException` / `IllegalArgumentException` de forma defensiva y degradar limpiamente a `FROST` sin provocar crash.
