# 00 — Phase 2B Executive Summary

**Proyecto:** PatataGram (fork de Telegram Android 13.0.2)  
**Rama:** `yulexgram-dev` | **Línea base:** Fase 2A (`PGE-P1-001` y `PGE-P1-004` corregidos y validados en Debug y Release)  
**Naturaleza:** Investigación, diseño técnico y especificación arquitectónica (sin implementación productiva ni compilación).

---

## 1. Propósito de la Fase 2B

Diseñar la evolución de `blur3` + `GlassEngine` + `LiquidGlassEffect` hacia **PatataGlassEngine**, cubriendo cinco pilares técnicos:

1. **Captura adaptativa (`DownscaleScrollableNoiseSuppressor`):** Parametrización inteligente de `k` (`1`, `2`, `4`), preservando la resolución de salida del blur (`1/4` / `1/8`) y manteniendo `allowNoiseSuppress` selectivo.
2. **Mejoras del shader AGSL (`liquid_glass_shader.agsl`):** Protección de límites `uv` con `clamp(...)` en espacio de píxeles del nodo, más diseño clean-room de Fresnel rim, specular highlight direccional y dispersión RGB opcional.
3. **Optimización de `RenderEffect` (`LiquidGlassEffect.java`):** Separación de compilación única (`RuntimeShader`), dirty flags por grupo de uniforms (geometría vs óptica), umbral de cambio y actualización agrupada.
4. **Arquitectura unificada de tres perfiles (`FULL`, `FROST`, `TINT`):** Un único motor (`PatataGlassEngine`) con configuración compartida (`PatataGlassConfig`, `PatataGlassProfile`, `PatataGlassQualityTier`), compatibilidad API 23–37 y persistencia retrocompatible con `KEY_LIQUID_GLASS_ENABLED`.
5. **Estrategia de superficies y dispositivos:** Asignación selectiva de `FULL`/`FROST`/`TINT` por tipo de superficie, `SnapshotBackdrop` para popups/diálogos estáticos, y plan de verificación física en **Galaxy S20 FE** (Adreno 650, 120 Hz, Android 16) y **Galaxy Tab S10 FE** (Exynos 1580 / Xclipse 540, gran formato, Android 17).

---

## 2. Índice de Documentos (`docs/research/PatataGlassEngine_Phase2B/`)

- `01_CAPTURE_PIPELINE_ANALYSIS.md` — Pipeline actual de captura y compresión/escala en `blur3`.
- `02_ADAPTIVE_CAPTURE_DESIGN.md` — Diseño adaptativo de `k` (`1`, `2`, `4`), `SnapshotBackdrop` y política de `allowNoiseSuppress`.
- `03_AGSL_SHADER_ANALYSIS.md` — Análisis UV, `clamp`, Fresnel, specular y dispersión RGB en AGSL.
- `04_RENDEREFFECT_OPTIMIZATION.md` — Optimización de `RuntimeShader`, `RenderEffect` y animaciones.
- `05_FULL_PROFILE_SPECIFICATION.md` — Especificación técnica del perfil `FULL`.
- `06_FROST_PROFILE_SPECIFICATION.md` — Especificación técnica del perfil `FROST`.
- `07_TINT_PROFILE_SPECIFICATION.md` — Especificación técnica del perfil `TINT`.
- `08_SHARED_PROFILE_ARCHITECTURE.md` — Arquitectura compartida (`PatataGlassConfig`, `PatataGlassProfile`, `PatataGlassQualityTier`).
- `09_DEVICE_COMPATIBILITY.md` — Matriz de compatibilidad API 23–37 y fallbacks.
- `10_CONSUMER_INTEGRATION_PLAN.md` — Asignación de perfiles por superficie y plan de adopción.
- `11_PERFORMANCE_AND_MEMORY_RISKS.md` — Riesgos en S20 FE y Tab S10 FE.
- `12_IMPLEMENTATION_ROADMAP.md` — Hoja de ruta por etapas (Fase 3A–3D).
- `13_TESTING_AND_BENCHMARK_PLAN.md` — Plan de pruebas y telemetría física.
- `14_LICENSE_AND_CLEAN_ROOM.md` — Cumplimiento GPL-2.0 y diseño clean-room.
- `15_TECHNICAL_EVIDENCE.md` — Evidencias exactas del código fuente.
