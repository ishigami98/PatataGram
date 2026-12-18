# 01 — Implementación de `PatataCapturePolicy`

**Archivos nuevos:** `PatataSurfaceType.java`, `PatataCapturePolicy.java` (`org.telegram.messenger.patatagram.glass`).

| Perfil / Tier | Superficie / Condición | `k` | `allowNoiseSuppress` | Motivo (`reason`) |
|---|---|---|---|---|
| `TINT` (`TIER_0_TINT`) | Cualquiera | `1` (sin captura) | `false` | `tint_no_capture` |
| `FROST` (`TIER_1_GPU_FROST`) | `PERFORMANCE_CLASS_LOW` | `8` | `false` | `frost_low_perf_k8` |
| `FROST` (`TIER_1_GPU_FROST`) | Área ≤ `300,000 px` o `MAIN_TABS` / `EMOJI_PICKER` | `2` | `false` | `frost_small_surface_k2` |
| `FROST` (`TIER_1_GPU_FROST`) | Listas grandes / normales | `4` | `false` | `frost_balanced_k4` |
| `FULL` | Pequeña o estática (`MAIN_TABS`, `EMOJI_PICKER`, `SETTINGS_LIST`, etc.) y `perf != LOW` | `1` | `false` | `full_small_or_static_k1` |
| `FULL` | Pequeña o estática y `PERFORMANCE_CLASS_LOW` | `2` | `false` | `full_small_low_perf_k2` |
| `FULL` | Lista pesada (`CHAT_LIST`, `DIALOGS_LIST`, `ADMIN_LOG_LIST`) en `LOW` | `4` | `false` | `full_heavy_low_perf_k4` |
| `FULL` | Lista pesada en Tablet, `>= 90 Hz` (ej. S20 FE) o `AVERAGE` | `2` | `false` | `full_heavy_adaptive_k2` |
| `FULL` | Lista pesada en teléfono 60 Hz `HIGH` | `1` | `false` | `full_heavy_high_60hz_k1` |
