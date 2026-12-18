# 04 — Implementación de Fresnel Rim

- Reutiliza `n_sin` y `sd` ya calculados en el bisel (`rimZone = smoothstep(-thickness * 1.15, -0.5, sd)`).
- Fórmula clean-room: `fresnel = pow(clamp(1.0 - n_sin, 0.0, 1.0), max(fresnel_exponent, 0.5)) * fresnel_intensity * rimZone`.
- El resultado modula `rim_color_premultiplied` (`0x96FFFFFF` en superficies generales, `0xB8FFFFFF` en lente activa) creando un halo vítreo curvo que se atenúa suavemente hacia el interior en lugar de dibujar una línea plana uniforme.
