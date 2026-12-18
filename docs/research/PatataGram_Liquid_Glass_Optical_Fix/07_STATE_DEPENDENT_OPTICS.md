# 07 — State-Dependent Optics

## Parámetros diferenciados en `MainTabsLayout.drawExtremeAgslLens`
| Estado | `lensPressProgress` | Magnificación (`magBoost`) | Refracción (`refractBoost`) | Dispersión (`dispBoost`) | Fresnel / Especular | Sombra interna |
|---|---|---|---|---|---|---|
| **`IDLE`** | `0.0f` | `0.55f` (moderada, legible) | `0.40f` (bisel suave) | `0.15f` | `0.55f` | `0.20f` |
| **`PRESS`** | `0 -> 1` | `0.55f -> 1.15f` | `0.40f -> 1.10f` | `0.15f -> 0.70f` | `0.55f -> 1.15f` | `0.20f -> 0.85f` |
| **`DRAGGING`** | `~1.0f` | `+ 0.22 * |vel|` | `+ 0.22 * |vel|` | `+ 0.11 * |vel|` | `1.15f` | `0.85f` |
| **`SETTLING`** | `1 -> 0` | Interpolación suave por resorte | Interpolación suave | Interpolación suave | Interpolación suave | Interpolación suave |
| **`SELECTED`** | `-> 0.0f` | Destaca el destino mientras estabiliza | Estabiliza a reposo | Estabiliza a reposo | Estabiliza a reposo | Estabiliza a reposo |
