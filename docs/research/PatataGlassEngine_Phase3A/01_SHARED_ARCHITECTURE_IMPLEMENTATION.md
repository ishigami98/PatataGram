# 01 — Implementación de la Arquitectura Compartida

**Paquete nuevo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/glass/`

1. **`PatataGlassProfile.java`:** Enum `FULL("full")`, `FROST("frost")`, `TINT("tint")` con `fromStorageKey(key, fallback)` resistente a `null`, mayúsculas y valores corruptos.
2. **`PatataGlassQualityTier.java`:** Enum `TIER_0_TINT`, `TIER_1_GPU_FROST`, `TIER_2_AGSL_LIQUID`. Separa claramente la preferencia del usuario de las capacidades reales del dispositivo.
3. **`PatataGlassConfig.java`:** Centraliza:
   - `getSelectedProfile()` / `setSelectedProfile(profile)`
   - `resolveEffectiveTier()` (mapea `FULL` → `TIER_2` en API 33+, `TIER_1` en API 31–32, `TIER_0` en API < 31; `FROST` → `TIER_1` en API 31+; `TINT` → `TIER_0`)
   - `isCaptureAndBlurEnabled()`, `isAgslRefractionEnabled()`, `isFullGlassSelected()`
   - `getTintAlpha(isDark)`, `getBlurRadiusDp()`, `getRefractionIntensity()`.
