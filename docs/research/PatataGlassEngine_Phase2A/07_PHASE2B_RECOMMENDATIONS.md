# 07 — Recomendaciones para Fase 2B

Una vez que el usuario compile y valide la Fase 2A en **Galaxy S20 FE** y **Galaxy Tab S10 FE**, los siguientes pasos recomendados para **Fase 2B** son:

1. **Limpieza P3 menor:** Sustituir `c.save();` por `c.restore();` en `BlurredBackgroundDrawableRenderNode.java:132`.
2. **Endurecimiento de Shader AGSL (`liquid_glass_shader.agsl`):** Añadir `clamp(uv, float2(0.5), resolution - float2(0.5))` para proteger bordes sin `outset`.
3. **Captura adaptativa (`DownscaleScrollableNoiseSuppressor`):** Parametrizar `k` (`1` vs `2`) manteniendo la resolución de salida del blur (`1/4`), y realizar pruebas comparativas `dumpsys gfxinfo` en S20 FE y Tab S10 FE antes de diseñar la unificación de invalidación o perfiles de calidad (`FULL`, `FROST`, `TINT`).
