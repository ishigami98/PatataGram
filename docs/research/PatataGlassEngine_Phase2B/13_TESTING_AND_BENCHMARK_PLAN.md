# 13 — Plan de Pruebas y Benchmarks Físicos

Las siguientes pruebas deben ejecutarse en **Samsung Galaxy S20 FE** y **Samsung Galaxy Tab S10 FE** tras implementar cada etapa de Fase 3:

1. **Fluidez (`framestats`):**
   - `adb shell dumpsys gfxinfo org.telegram.messenger.patatagram reset`
   - Scroll continuo 20 s en `DialogsActivity` y `ChatActivity` con cada perfil (`FULL` `k=1` vs `k=2`, `FROST`, `TINT`).
   - Recoger p50, p90, p95, p99 de frame time y janky frames (`adb shell dumpsys gfxinfo org.telegram.messenger.patatagram`).
2. **Estabilidad térmica y batería:**
   - Sesión de 10 minutos alternando scroll en chat y navegación entre pestañas en `FULL` vs `FROST`.
3. **Memoria y GC:**
   - Comparar tamaño de heap nativo/gráfico (`dumpsys meminfo org.telegram.messenger.patatagram`) entre `FULL`, `FROST` y `TINT` en teléfono y tablet.
4. **Inspección visual:**
   - Bordes de cápsulas con `outset` pequeño (`dp(8)`): verificar ausencia de artefactos negros/transparentes tras `clamp(uv)`.
   - Legibilidad de texto e iconos en temas Claro, Oscuro, Twilight, Cotton Candy y Material You.
   - Multi-window / split-screen y panel doble en Tab S10 FE.
