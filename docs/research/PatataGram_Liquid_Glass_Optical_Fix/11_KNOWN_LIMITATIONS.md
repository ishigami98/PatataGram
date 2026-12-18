# 11 — Known Limitations

1. **Pendiente de compilación y prueba física en dispositivo:**
   - No se ejecutó Gradle ni pruebas en Galaxy S20 FE / Galaxy Tab S10 FE durante esta sesión.
2. **Rendimiento de `viewPager.draw(fc)` durante arrastre activo:**
   - Capturar el rectángulo recortado `(w x h)` de `viewPager` en `lensFillNode` ocurre solo en el área pequeña de la lente (~`110dp x 72dp`). Si un fragmento hijo realiza trabajo pesado en `draw()`, deberá observarse fluidez en dispositivo real; `PatataGlassConfig` sigue permitiendo cambiar a `FROST` o `TINT`.
3. **Respaldo para `FROST`:**
   - El perfil `FROST` sigue usando `iBlur3SourceTabGlass` para mantener su efecto esmerilado nativo, ahora con `drawCrispTabsOverlay` encima para legibilidad.
