# 11 — Limitaciones Conocidas en Fase 3B

1. **Consumidores secundarios:** Fragmentos secundarios (`ProfileActivity`, `StatisticActivity`, `TopicsFragment`, `ChatAttachAlert`, `ShareAlert`, `StarGiftPreviewSheet`) siguen usando `new DownscaleScrollableNoiseSuppressor()` por defecto (`GENERIC`, no adaptativo) hasta su integración futura.
2. **Shader AGSL sin cambios:** `liquid_glass_shader.agsl` aún no incluye `clamp(uv)` ni mejoras visuales Fresnel/Specular/RGB dispersion (reservado para Fase 3C).
3. **Mediciones físicas pendientes:** Las ganancias reales de frametime (`dumpsys gfxinfo`) y estabilidad visual de `k = 2` en `FULL` / `k = 4` en `FROST` deben verificarse en **S20 FE** y **Tab S10 FE**.
