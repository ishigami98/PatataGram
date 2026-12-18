# 14 — Licencias y Diseño Clean-Room

- **Licencia del proyecto:** PatataGram es un fork de Telegram Android bajo **GPL-2.0**.
- **Base reutilizada:** Todo el núcleo `blur3`, `GlassEngine`, `LiquidGlassEffect` y `liquid_glass_shader.agsl` proviene directamente del árbol fuente de PatataGram/Telegram 13.0.2.
- **Política Clean-Room:**
  - Ninguna línea de código Java, Kotlin o shader GLSL/AGSL fue copiada ni adaptada de `GlassmorphismEngine`, `BitChord` u otros proyectos externos.
  - Los conceptos ópticos propuestos para Fase 3C (edge `clamp(uv)`, Fresnel rim sobre `n_cos`/`n_sin` del SDF existente, producto escalar especular direccional y evaluación RGB escalonada) derivan directamente de ecuaciones físicas estándar de óptica/gráficos por ordenador aplicadas sobre la estructura existente de `liquid_glass_shader.agsl`.
