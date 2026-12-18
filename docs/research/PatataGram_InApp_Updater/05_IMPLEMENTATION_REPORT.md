# 05 — Informe de Implementación

## Archivos Creados y Modificados

- **Modificados:**
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateInfo.java`
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateManager.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
  - `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java`
  - `TMessagesProj/src/main/res/values/strings.xml`
  - `TMessagesProj/src/main/res/values-es/strings.xml`
- **Creados:**
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataReleaseNotesParser.java`
  - `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataUpdateDialog.java`

## Protecciones Respetadas

- No se modificó `LiquidGlassBar`, sus shaders ni el motor Liquid Glass / Blur global.
- No se ejecutó Gradle ni se realizaron commits, pushes o tags.

## Correcciones Posteriores a la Auditoría (2 P1 y 4 P2)

- **P1 #1 (`PatataReleaseNotesParser`):** redirecciones manuales con `setInstanceFollowRedirects(false)`, límite `MAX_IMAGE_REDIRECTS = 5`, detección de bucles y validación por salto con `PatataUpdateManager.isTrustedGitHubHttpsUrl`.
- **P1 #2 (`PatataSettingsActivity`):** añadido `pendingOpenModalAfterCheck` para abrir `PatataUpdateDialog` automáticamente solo tras pulsar `ITEM_UPDATE_CHECK`, evitando reaperturas involuntarias tras `Later` / `Remind Me Later` o retorno del instalador.
- **P2 #1 (`PatataUpdateDialog` + `strings.xml` + `values-es/strings.xml`):** externalizados todos los subtítulos y mensajes de error (`PatataUpdateSub*`, `PatataUpdateErrorSha256`, `PatataUpdateErrorGeneric`).
- **P2 #2 (`PatataUpdateDialog.onMeasure`):** uso de `MeasureSpec.getSize(...)` para tablets y Samsung DeX.
- **P2 #3 (`PatataUpdateManager.startDownload`):** `verifyApkFile(partFile, info)` ejecutado antes del `renameTo(targetFile)` y comprobaciones de `downloadGeneration` antes y después de renombrar.
- **P2 #4 (`PatataReleaseNotesParser`):** política estricta `https://` (`isSafeHttpsUrl`) para enlaces Markdown y URLs en notas de versión.
