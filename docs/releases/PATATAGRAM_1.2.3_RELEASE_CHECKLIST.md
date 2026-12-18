# Checklist de lanzamiento manual — PatataGram 1.2.3 (Update System Preview)

Este checklist resume los pasos manuales que debe completar el mantenedor para compilar, validar y publicar **PatataGram 1.2.3** en GitHub Releases.

---

## Estado previo ya completado en Git

- Rama de trabajo: `yulexgram-dev` (sin modificar `main`).
- Versión actualizada a `1.2.3` (`PATATA_VERSION_CODE = 5`, `APP_VERSION_CODE = 7178` → `afat = 71789`, `bundleAfat = 71781`).
- Documentación actualizada: `README.md`, `CHANGELOG.md` y `docs/releases/PATATAGRAM_1.2.3_RELEASE_NOTES.md`.
- Commit y tag anotado `v1.2.3` publicados en `origin`.
- **Pendiente deliberadamente:** compilación del APK y creación/publicación de la GitHub Release.

---

## Pasos manuales obligatorios

### 1. Verificar el repositorio local antes de compilar
- [ ] Confirmar que estás en la rama `yulexgram-dev` sincronizada con `origin/yulexgram-dev`.
- [ ] Confirmar que existe el tag `v1.2.3` apuntando al commit de lanzamiento.
- [ ] Confirmar que tus credenciales de firma Release (`local.properties` / keystore local) están configuradas fuera de Git.

### 2. Compilar manualmente el APK Release
- [ ] Ejecutar la compilación Release manualmente (desde Android Studio o terminal):
  ```powershell
  .\gradlew :TMessagesProj_App:assembleAfatRelease
  ```
- [ ] Confirmar que la compilación finaliza sin errores ni warnings bloqueantes.

### 3. Localizar y renombrar el APK generado
- [ ] Comprobar que existe el APK generado en:
  `TMessagesProj_App/build/outputs/apk/afat/release/app.apk`
- [ ] Verificar que el archivo no está vacío y está firmado con la clave Release de PatataGram.
- [ ] Copiar o renombrar el archivo para publicación como:
  **`PatataGram-1.2.3.apk`**

### 4. Validar el APK en dispositivo físico
- [ ] Instalar `PatataGram-1.2.3.apk` sobre una instalación previa (`1.2.2`) y verificar que actualiza sin perder sesión ni datos.
- [ ] Confirmar que la versión mostrada en Ajustes es **PatataGram 1.2.3** (`71789`).
- [ ] Comprobar que al abrir la app tras actualizar **NO** redirige automáticamente a *«Alertas en pantalla completa»*.
- [ ] Comprobar que **Liquid Glass**, **Blur** y **Color sólido** funcionan correctamente y no provocan crashes (`RenderNode`).
- [ ] Comprobar que no hay títulos superpuestos en `ActionBar` al entrar/salir de submenús o al quitar el fondo global.
- [ ] Probar el **Selector Inteligente de Galerías** en el editor de fondo global.
- [ ] Probar **Ajustes → PatataGram → Buscar actualizaciones** para verificar que el actualizador responde sin errores.

### 5. Crear la GitHub Release sobre el tag `v1.2.3`
- [ ] Abrir `https://github.com/ishigami98/PatataGram/releases/new`.
- [ ] Seleccionar el tag existente **`v1.2.3`**.
- [ ] Usar como título:
  **`PatataGram 1.2.3 — Update System Preview`**
- [ ] Copiar el contenido de `docs/releases/PATATAGRAM_1.2.3_RELEASE_NOTES.md` en la descripción de la Release.

### 6. Adjuntar el APK Release (paso crítico)
- [ ] Adjuntar el archivo **`PatataGram-1.2.3.apk`** en los assets de la Release.
- [ ] **NO publicar la Release sin el APK adjunto:** el actualizador in-app consulta GitHub Releases y necesita un asset `.apk` válido para ofrecer la descarga.

### 7. Publicar y verificar
- [ ] Marcar como *Pre-release* solo si deseas limitar su visibilidad; si deseas que los usuarios actuales de `1.2.2` la reciban como actualización estable, publicarla como Release normal.
- [ ] Pulsar **Publish release**.
- [ ] Comprobar que el enlace de descarga de `PatataGram-1.2.3.apk` funciona correctamente.

### 8. Preparar la prueba end-to-end del actualizador in-app
- [ ] Con `1.2.3` instalado en dispositivo físico, planificar una prueba real de actualización hacia una versión posterior (`1.2.4` o prueba controlada) para validar descarga con progreso, verificación de firma/paquete e instalación in-app de extremo a extremo.
