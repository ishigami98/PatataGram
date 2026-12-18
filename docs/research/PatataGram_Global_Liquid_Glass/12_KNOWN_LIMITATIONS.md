# 12 — Known Limitations

1. **Pendiente de compilación y prueba física:**
   - La compilación con Gradle (`./gradlew assembleAfatDebug` / `./gradlew assembleAfatRelease`) y la verificación en dispositivo real (S20 FE / Tab S10 FE / DeX) deben realizarse manualmente por el usuario.
2. **Transparencia frente a fondos muy contrastados:**
   - Se calibraron las opacidades de `BlurredBackgroundProviderImpl` a `0.36f–0.38f` para paneles y `0.48f–0.52f` para menús (`scrimMenuBackground` / `messageMenuBackground`) buscando equilibrio entre refracción visible del PR #1 y legibilidad; podrá ajustarse finamente tras inspección visual en Twilight y Cotton Candy.
3. **Superficies conservadas sin Liquid Glass:**
   - `PatataSettingsActivity` y listas densas de `ContactsActivity` conservan sus fondos estándar para priorizar legibilidad y rendimiento en scroll.
