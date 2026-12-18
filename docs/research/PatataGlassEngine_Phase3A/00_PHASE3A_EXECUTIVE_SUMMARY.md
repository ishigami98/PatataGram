# 00 — Phase 3A Executive Summary

**Proyecto:** PatataGram (fork de Telegram Android 13.0.2)  
**Rama:** `yulexgram-dev` | **Línea base:** Fase 2A + Diseño Fase 2B  
**Alcance:** Implementación de los tres perfiles (`FULL`, `FROST`, `TINT`) sobre un único motor unificado (`blur3` + `GlassEngine` + `PatataGlassConfig`) e integración persistente en `PatataSettingsActivity`.

---

## 1. Arquitectura Implementada

```mermaid
flowchart TD
    S["PatataSettingsActivity\n(FULL / FROST / TINT)"] --> PC["PatataConfig\n(KEY_GLASS_PROFILE + migración)"]
    PC --> GC["PatataGlassConfig\n(resolveEffectiveTier + parámetros)"]
    GC --> LM["LiteMode\n(FLAG_LIQUID_GLASS <-> FULL)"]
    GC --> F["BlurredBackgroundDrawableViewFactory"]
    GC --> SRN["BlurredBackgroundSourceRenderNode"]
    GC --> CPT["BlurredBackgroundColorProviderThemed"]
    F -->|"FULL + API 33+"| LGE["BlurredBackgroundDrawableRenderNode\n+ LiquidGlassEffect (AGSL)"]
    F -->|"FROST o FULL (API 31-32)"| FR["BlurredBackgroundDrawableRenderNode\n(Blur GPU sin LiquidGlassEffect)"]
    F -->|"TINT o API < 31"| TN["BlurredBackgroundDrawableSource\n+ NinePatchDrawable (sin captura/blur)"]
```

---

## 2. Resumen de Verificación Estática

- **FULL:** Captura activa, blur GPU `6dp` + `SaturationX3`, `LiquidGlassEffect` (AGSL) en API 33+, fallback automático a `TIER_1_GPU_FROST` en API 31–32.
- **FROST:** Captura activa, blur GPU `40dp` + `SaturationX3`, `LiquidGlassEffect` **nunca instanciado**, `RuntimeShader` desactivado.
- **TINT:** Sin captura (`isCaptureAndBlurEnabled() == false`), sin `DownscaleScrollableNoiseSuppressor`, sin `RenderEffect`, sin `RuntimeShader`, reutilizando `BlurredBackgroundSourceColor` + `NinePatchDrawable`.
- **Migración:** Conserva `KEY_LIQUID_GLASS_ENABLED` (`true` → `FULL`, `false` → `TINT`) usando claves de texto estables (`"full"`, `"frost"`, `"tint"`).
