# 08 — Arquitectura Compartida de los Tres Perfiles

**Objetivo:** Un único `PatataGlassEngine` donde `FULL`, `FROST` y `TINT` comparten geometría, colores, `GlassEngine`, invalidación y ciclo de vida, variando únicamente el pipeline gráfico ejecutado.

---

## 1. Componentes Propuestos (Sobre `PatataConfig` y `blur3`)

```mermaid
classDiagram
    class PatataGlassProfile {
        <<enum>>
        TINT
        FROST
        FULL
    }
    class PatataGlassQualityTier {
        <<enum>>
        TIER_0_TINT
        TIER_1_GPU_FROST
        TIER_2_AGSL_LIQUID
    }
    class PatataGlassConfig {
        +getProfile() PatataGlassProfile
        +setProfile(PatataGlassProfile)
        +resolveEffectiveTier(Context) PatataGlassQualityTier
        +getCaptureDownscaleFactor(SurfaceType) int
        +isNoiseSuppressAllowed(SurfaceType) boolean
        +isRgbDispersionEnabled() boolean
        +getTintAlpha(boolean isDark) float
    }
    class GlassEngine {
        +registerDrawable(View, BlurredBackgroundDrawable)
        +unregisterDrawable(BlurredBackgroundDrawable)
        +clearViews()
        +destroy()
    }
    PatataGlassConfig --> PatataGlassProfile
    PatataGlassConfig --> PatataGlassQualityTier
    GlassEngine ..> PatataGlassConfig : consulta perfil activo
```

### Integración con Clases Existentes (`VERIFICADO`)
- **`PatataConfig.java`:** Ya gestiona `KEY_LIQUID_GLASS_ENABLED` (`"patata_liquid_glass_enabled"`) y sincroniza `LiteMode.FLAG_LIQUID_GLASS`.
  - Se añadirá `KEY_GLASS_PROFILE = "patata_glass_profile"` (`0 = TINT`, `1 = FROST`, `2 = FULL`).
  - **Migración retrocompatible:** Si `KEY_GLASS_PROFILE` no existe todavía:
    - Si `KEY_LIQUID_GLASS_ENABLED == true` → inicializar a `FULL`.
    - Si `KEY_LIQUID_GLASS_ENABLED == false` → inicializar a `TINT` (o `FROST` si `SharedConfig.chatBlurEnabled()` estaba activo, preservando el comportamiento visual previo de Telegram).
  - Mantener `isLiquidGlassEnabled()` / `LiteMode.FLAG_LIQUID_GLASS` sincronizados: `FULL` activa `FLAG_LIQUID_GLASS | FLAG_CHAT_BLUR`; `FROST` activa `FLAG_CHAT_BLUR` y desactiva `FLAG_LIQUID_GLASS`; `TINT` desactiva `FLAG_LIQUID_GLASS` en las superficies gestionadas por `PatataGlassEngine`.

---

## 2. Matriz Funcional Comparativa Final

| Característica | `FULL` | `FROST` | `TINT` |
|---|---|---|---|
| **Captura del fondo (`IBlur3Capture`)** | Sí (`k = 1` o `2`) | Sí (`k = 4` o `8`) | No |
| **Blur GPU (`DownscaleScrollableNoiseSuppressor`)** | Sí (`6dp` + `SaturationX3`) | Sí (`40dp` + `SaturationX3`) | No |
| **Refracción AGSL (`LiquidGlassEffect`)** | Sí (API 33+; fallback blur en 31–32) | No | No |
| **Fresnel Rim + Specular en AGSL** | Sí (API 33+) | No (solo `strokeTop/Bottom`) | No (solo `strokeTop/Bottom` opcional) |
| **Dispersión RGB** | Opcional (gama alta / toggle) | No | No |
| **Tinte, Opacidad, Radios, `GlassEngine`** | Compartido | Compartido | Compartido |
| **Coste esperado** | Alto (optimizable con `k=2`) | Medio | Muy bajo |
