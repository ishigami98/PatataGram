# 02 — Diseño de Captura Adaptativa (`k = 1`, `k = 2`, `k = 4`)

**Objetivo:** Reducir el coste de rasterización inicial en `DownscaleScrollableNoiseSuppressor` sin degradar la calidad visual de `FULL` ni romper `allowNoiseSuppress`.

---

## 1. Comparativa Teórica de `k` (`VERIFICADO` en fórmulas; impacto GPU `NO VERIFICABLE` sin pruebas físicas)

Manteniendo constante la resolución del buffer de blur Glass en **`W/4 x H/4`** (ajustando `glassScale = 4 / k`):

| Métrica | `k = 1` (`glassScale = 4`) | `k = 2` (`glassScale = 2`) | `k = 4` (`glassScale = 1`) |
|---|---|---|---|
| **Resolución de captura (`SourcePart.renderNode`)** | `W x H` (`100%`) | `(W/2) x (H/2)` (`25%`) | `(W/4) x (H/4)` (`6.25%`) |
| **Memoria de textura intermedia de captura** | `100%` | `25%` (estimación teórica) | `6.25%` (estimación teórica) |
| **Resolución de blur Glass (`renderNodesForGlass`)** | `W/4 x H/4` | `W/4 x H/4` | `W/4 x H/4` |
| **Resolución de shader AGSL (`renderNodeFill`)** | `W x H` | `W x H` | `W x H` |
| **Riesgo de aliasing en líneas de 1px / texto pequeño** | Mínimo (filtrado HWUI 4x) | Bajo-Moderado | Alto (muestreo directo 1/4 sin pre-filtro) |
| **Compatibilidad con `allowNoiseSuppress`** | Óptima (paso 1px) | Parcial (módulo 2px) | Inútil (`glassScale = 1 < 2`) |

---

## 2. Política Adaptativa Propuesta (`PatataCapturePolicy`)

Se propone seleccionar `(k, allowNoiseSuppress)` dinámicamente al inicializar el `DownscaleScrollableNoiseSuppressor` de cada pantalla según 5 señales ya disponibles en el código (`SharedConfig.getDevicePerformanceClass()`, `AndroidUtilities.screenRefreshRate`, `AndroidUtilities.isTablet()`, perfil activo y tipo de consumidor):

1. **Perfil `TINT`:** No instancia ni ejecuta `DownscaleScrollableNoiseSuppressor` (`0%` coste de captura).
2. **Perfil `FROST`:**
   - Si no requiere blur suave 6dp (usa solo `DRAW_FROSTED_GLASS` de `40dp`), usar **`k = 4`** (o `k = 8` cuando `!allowNoiseSuppress`), ahorrando hasta `75%–98%` de píxeles en captura inicial.
3. **Perfil `FULL`:**
   - **Teléfono gama alta / normal a 60Hz (`!isTablet() && screenRefreshRate <= 65f`):** `k = 1` en barras pequeñas (`ActionBar`, `MainTabs`) o `k = 2` en `ChatActivity` si se detecta caída de frames en pruebas físicas.
   - **120 Hz (`screenRefreshRate >= 90f`, ej. S20 FE) o Tablet (`isTablet()`, ej. Tab S10 FE) o `PERFORMANCE_CLASS_AVERAGE`:** **`k = 2`** por defecto en listas dinámicas (`DialogsActivity`, `ChatActivity`).
   - **Consumidores estáticos / popups:** Usar **`SnapshotBackdrop`** (captura única al abrir el diálogo/menú, sin re-captura por frame).

---

## 3. Política Selectiva para `allowNoiseSuppress`

- **Regla estricta:** Nunca forzar `k = 1` globalmente para habilitar `allowNoiseSuppress`.
- Mantener `allowNoiseSuppress = true` únicamente cuando **`k == 1`** y el consumidor reporta `onScrolled(dx, dy)` de forma completa (ej. `PremiumPreviewFragment`, o `DialogsActivity` en modo `FULL` 60 Hz si las pruebas físicas muestran shimmer en texto pequeño).
- Cuando `k >= 2`, `allowNoiseSuppress` permanece `false` para no anular el ahorro de captura.
