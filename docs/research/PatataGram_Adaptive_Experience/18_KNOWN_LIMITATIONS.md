# 18 — Known Limitations

1. **Sin compilación ni ejecución física en esta sesión:**
   - La compilación Gradle y las pruebas reales en Galaxy S20 FE (Android 16 / DeX) y Galaxy Tab S10 FE (Android 17 / DeX) deben ejecutarse manualmente por el usuario.
2. **Actualizaciones entre variantes Debug y Release:**
   - Una instalación `org.telegram.messenger.patatagram.debug` firmada con keystore de depuración no puede actualizarse con el APK Release oficial (`org.telegram.messenger.patatagram`); `PatataUpdateManager` bloquea esta operación deliberadamente por seguridad.
3. **Metadatos `versionCode` y `sha256` en GitHub Releases:**
   - Si una release publicada en GitHub no incluye `versionCode:` en el cuerpo ni `digest` / `sha256:` en el asset o notas, el comparador recurre a comparación semántica de `versionName` (`tag_name`) y la validación post-descarga se apoya en tamaño exacto, `packageName`, `versionCode` del APK y verificación obligatoria del certificado de firma frente a la app instalada.
4. **Calibración visual de la lupa:**
   - La intensidad de magnificación (`0.42f`) y curvatura (`1.35f`) están calibradas para resultar claramente visibles sin ilegibilidad; pueden ajustarse desde los presets de intensidad en Ajustes de PatataGram.
