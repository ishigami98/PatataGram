# 17 — Known Limitations

1. **Sin compilación ni ejecución física en esta sesión:**
   - Respetando la restricción del proyecto, no se ejecutó Gradle ni se instaló el APK en dispositivo. Cualquier detalle de compilación o ajuste fino visual deberá validarse tras la compilación manual del usuario.
2. **Disponibilidad de AGSL por versión de Android:**
   - Los efectos de refracción, dispersión cromática de 5 muestras y especular/Fresnel por `RuntimeShader` requieren Android 13+ (API 33+). En API 31–32 se utiliza `FROST` y en API < 31 `TINT`.
3. **Ajuste visual de parámetros en pantallas reales:**
   - Los valores por defecto (`0.90f` refracción, `0.85f` Fresnel, `0.80f` especular, `0.35f` sombra interna, dispersión `0.45f` cuando está activa) se calibraron estáticamente; pueden requerir ajuste fino tras probar en Galaxy S20 FE (AMOLED) y Galaxy Tab S10 FE (pantalla grande / LCD/IPS) según brillo y densidad de contenido.
4. **Coste de ancho de banda con dispersión activa:**
   - La dispersión cromática realiza 5 lecturas de textura en el borde de la lente. Si se percibe caída de FPS en listas densas o tablets de alta resolución, el usuario puede desactivarla desde **Ajustes → PatataGram** (`ITEM_GLASS_DISPERSION`).
