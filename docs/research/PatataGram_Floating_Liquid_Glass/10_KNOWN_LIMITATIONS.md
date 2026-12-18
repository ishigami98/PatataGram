# 10 — Known Limitations

1. **Pendiente de compilación y prueba física:**
   - La compilación Release/Debug y la verificación visual y táctil en Galaxy S20 FE (Android 16) y Galaxy Tab S10 FE (Android 17) deben realizarse manualmente por el usuario.
2. **Disponibilidad de `RuntimeShader` por API:**
   - La refracción y magnificación óptica AGSL completa en `floatingLensOverlay` requieren Android 13+ (API 33+, perfil `FULL`). En API 31–32 (`FROST`) se muestra la lente esmerilada flotante sin refracción AGSL, y en API < 31 (`TINT`) el selector translúcido.
3. **Interacción con `tabsView` en reposo (`IDLE`):**
   - En reposo (`FULL`), `drawFloatingLens` dibuja la lente AGSL sobre la pestaña seleccionada mientras `GlassTabView` conserva su indicador base; el ajuste fino de opacidad/intensidad en reposo frente al modo activo puede calibrarse tras inspección en pantalla real.
