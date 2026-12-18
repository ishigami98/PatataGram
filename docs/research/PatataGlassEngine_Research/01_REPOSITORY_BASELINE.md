# 01 — Repository Baseline

**Fecha de auditoría:** 2026-12-14  
**Repositorio:** `C:\Users\GRLL\Desktop\YulexGram`  
**Rama activa:** `yulexgram-dev`  
**Último commit:** `916ae722a Release PatataGram 1.2.2`  
**Estado:** `VERIFICADO` mediante `git branch --show-current`, `git log -1 --oneline` y `git status -u --short --ignore-submodules`.

---

## 1. Configuración de Compilación Relevante (`VERIFICADO`)

De `TMessagesProj/build.gradle` (líneas 112-140) y `gradle.properties` (líneas 16-20):
- `compileSdkVersion`: `36`
- `buildToolsVersion`: `36.0.0`
- `minSdkVersion`: `23`
- `targetSdkVersion`: `36`
- `sourceCompatibility` / `targetCompatibility`: `JavaVersion.VERSION_1_8`
- `APP_VERSION_CODE`: `7177`
- `APP_VERSION_NAME`: `13.0.2`
- `PATATA_VERSION_NAME`: `1.2.2`
- `APP_PACKAGE`: `org.telegram.messenger.patatagram`

---

## 2. Estado Previo del Árbol de Trabajo (`VERIFICADO`)

Todos los cambios preexistentes se conservaron intactos (no se ejecutó ninguna escritura en archivos de producción, ni comandos de modificación Git, ni compilación):

### Archivos rastreados modificados (`M`)
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`
- `TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsAdapter.java`
- `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
- `TMessagesProj/src/main/res/values-es/strings.xml`
- `TMessagesProj/src/main/res/values/strings.xml`

### Archivos sin seguimiento (`??`)
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/SoundStickerDescriptor.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/SoundStickerMetadata.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/SoundStickerPocHelper.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/SoundStickerValidationResult.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/soundstickers/SoundStickerValidator.java`
- `docs/changes/PATATAGRAM_HIDE_STORIES.md` / `docs/changes/PATATA_HIDE_STORIES.md`
- `docs/changes/PATATA_SETTINGS_REORGANIZATION.md`

---

## 3. Regla de Integridad de Esta Auditoría

Solo se crean documentos Markdown dentro de `docs/research/PatataGlassEngine_Research/`. Ningún archivo de código Java, AGSL, XML o Gradle fue modificado.
