# 12 — Recomendaciones para la Fase 3C

Tras compilar y validar Debug y Release de la Fase 3B en **Galaxy S20 FE** y **Galaxy Tab S10 FE**:

1. Aplicar `clamp(uv, half2(0.5), half2(resolution) - half2(0.5))` en `liquid_glass_shader.agsl`.
2. Evaluar e implementar de forma clean-room Fresnel rim, specular direccional y dispersión RGB opcional en `FULL`, medidos con `dumpsys gfxinfo`.
3. Revisar en Tab S10 FE el hashing de `TopicsFragment` (`DialogsActivity.java:2724, 2772`) si se observa trabajo redundante en modo dos columnas.
