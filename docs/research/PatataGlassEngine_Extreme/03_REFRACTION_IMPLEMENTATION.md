# 03 — Implementación de Refracción Física

- **Geometría:** `sdfRect(p, radius)` evalúa la distancia firmada exacta con 4 radios independientes por esquina.
- **Normales:** Gradiente discreto `(sdX - sd, sdY - sd)` ponderado por `n_cos = max(thickness + sd, 0.0) / max(thickness, 1.0)` y `n_sin = sqrt(max(1.0 - n_cos * n_cos, 0.0))`, logrando transición continua desde normal tangencial en el borde hasta normal perpendicular `(0, 0, 1)` en el centro plano.
- **Ley de Snell:** `refract(half3(0.0, 0.0, -1.0), normal, 1.0 / max(refract_index, 1.0))` con profundidad óptica `h` y longitud de refracción `refract_length`, escalado por `refract_intensity` (`0.90f` por defecto en `FULL` Expresivo, `1.25f` en Extremo).
