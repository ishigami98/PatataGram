# Informe de preparación de lanzamiento — PatataGram 1.2.3 (Update System Preview)

**Fecha:** 2026-12-18  
**Proyecto:** PatataGram (base Telegram Android `13.0.2`)  
**Repositorio local:** `C:\Users\GRLL\Desktop\YulexGram`  
**Repositorio remoto:** `https://github.com/ishigami98/PatataGram.git`  
**Rama de trabajo:** `yulexgram-dev` (rama `main` sin modificar)  
**Tag previsto:** `v1.2.3`  

---

## 1. Cambios de versión aplicados

| Archivo | Parámetro | Valor anterior (1.2.2) | Nuevo valor (1.2.3) |
| :--- | :--- | :--- | :--- |
| `gradle.properties` | `APP_VERSION_CODE` | `7177` | `7178` |
| `gradle.properties` | `APP_VERSION_NAME` | `13.0.2` | `13.0.2` |
| `gradle.properties` | `PATATA_VERSION_NAME` | `1.2.2` | `1.2.3` |
| `PatataConfig.java` | `PATATA_VERSION_NAME` | `"1.2.2"` | `"1.2.3"` |
| `PatataConfig.java` | `PATATA_VERSION_CODE` | `4` | `5` |
| `TMessagesProj_App/build.gradle` (derivado) | `afat` `versionCode` | `71779` | `71789` |
| `TMessagesProj_App/build.gradle` (derivado) | `bundleAfat` `versionCode` | `71771` | `71781` |

Identificadores de aplicación preservados sin cambios:
- Release: `org.telegram.messenger.patatagram`
- Debug: `org.telegram.messenger.patatagram.debug`
- Web: `org.telegram.messenger.patatagram.web`

---

## 2. Bloques funcionales integrados en 1.2.3

1. **In-App Updater (`org.telegram.messenger.patatagram.updater.*`):**
   - `PatataUpdateInfo`, `PatataUpdateManager`, `PatataReleaseNotesParser`, `PatataUpdateDialog`.
   - Integración en `PatataSettingsActivity` y `LaunchActivity`, más correcciones P1/P2 de la auditoría técnica.
2. **Motor Liquid Glass unificado y materiales por perfil:**
   - Pipeline independiente `org.telegram.ui.Components.liquidglass.*` y `org.telegram.messenger.patatagram.glass.*`.
   - 4 perfiles ópticos (`FOCAL_LENS`, `FLOATING_CONTROL`, `FROSTED_CHROME`, `CONTENT_FROST`), manteniendo `LiquidGlassBar` intacto.
   - Selector de estilo con vista previa (`PatataDesignStyleActivity`) y aislamiento estricto entre Liquid Glass, Blur y Color sólido.
   - Fondo global (`PatataHomeWallpaperManager`, `PatataWallpaperEditorActivity`, `PatataWallpaperMotionHelper`).
3. **Selector Inteligente de Galerías:**
   - `PatataGalleryPicker` con catálogo de galerías OEM, `<queries>` en `AndroidManifest.xml` y fallback `ACTION_OPEN_DOCUMENT`.
4. **Controles de lista de chats, DeX y UX:**
   - Opciones independientes de *Ocultar historias* (solo lista principal) y *Ocultar chats archivados*.
   - Soporte adaptativo para Samsung DeX / ventanas de escritorio y selector rápido de perfil.
5. **Estabilidad y correcciones críticas:**
   - Eliminación del crash `IllegalStateException: Recording currently in progress` en `RenderNode`.
   - Corrección de superposición de títulos/iconos en `ActionBar` y protección de `inActionMode` en `ActionBarLayout`.
   - Eliminación de la redirección automática a *«Alertas en pantalla completa»* (`USE_FULL_SCREEN_INTENT`) en `DialogsActivity`.

---

## 3. Documentación generada / actualizada

- `README.md` — Actualizado a PatataGram 1.2.3 (*Update System Preview*), novedades, características y guía de instalación manual.
- `CHANGELOG.md` — Nueva entrada `[1.2.3] — 2026-12-18 (Update System Preview)` preservando el historial anterior.
- `docs/releases/PATATAGRAM_1.2.3_RELEASE_NOTES.md` — Notas de lanzamiento listas para GitHub Release.
- `docs/releases/PATATAGRAM_1.2.3_RELEASE_CHECKLIST.md` — Checklist paso a paso para compilación, validación y publicación manual.
- `docs/releases/PATATAGRAM_1.2.3_PREPARATION_REPORT.md` — Este informe de preparación.

---

## 4. Exclusiones y verificaciones de seguridad

- **Excluido deliberadamente del commit:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/` (funcionalidad experimental no publicada).
- **Sin secretos ni binarios:** verificada la ausencia de keystores (`.jks`, `.keystore`), `local.properties`, tokens, API hashes privados o archivos `.apk` / `.aab` en el staging.
- **Restricciones respetadas:**
  - No se ejecutó Gradle ni ninguna compilación Debug/Release.
  - No se subió ningún APK ni binario.
  - No se publicó ninguna GitHub Release todavía.
  - No se modificó ni fusionó la rama `main`.

---

## 5. Pasos pendientes del usuario

1. Compilar manualmente `:TMessagesProj_App:assembleAfatRelease`.
2. Verificar y renombrar `TMessagesProj_App/build/outputs/apk/afat/release/app.apk` a `PatataGram-1.2.3.apk`.
3. Probar el APK en dispositivo físico siguiendo `docs/releases/PATATAGRAM_1.2.3_RELEASE_CHECKLIST.md`.
4. Crear y publicar la GitHub Release sobre el tag `v1.2.3` adjuntando `PatataGram-1.2.3.apk` y el texto de `docs/releases/PATATAGRAM_1.2.3_RELEASE_NOTES.md`.
