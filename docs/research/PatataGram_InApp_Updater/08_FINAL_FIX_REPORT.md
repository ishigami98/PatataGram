# 08 — Informe Final de Correcciones (In-App Updater)

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`

---

## 1. Problemas Originales Abordados

- **P1 #1:** `PatataReleaseNotesParser.loadPromoImageAsync` usaba `setInstanceFollowRedirects(true)` sin validar saltos de redirección.
- **P1 #2:** `PatataSettingsActivity.onUpdateStateChanged` reabría automáticamente `PatataUpdateDialog` sin distinguir si el usuario había cerrado el diálogo.
- **P2 #1:** Textos visibles de subtítulos y errores codificados literalmente en inglés dentro de `PatataUpdateDialog.java`.
- **P2 #2:** `cardView.onMeasure` dependía de `AndroidUtilities.displaySize` en lugar de `MeasureSpec`, afectando a Samsung DeX / ventanas redimensionables.
- **P2 #3:** Posible archivo `targetFile` residual si se cancelaba justo durante `VERIFYING` tras `partFile.renameTo(targetFile)`.
- **P2 #4:** `PatataReleaseNotesParser` admitía `http://` además de `https://` en enlaces Markdown.

---

## 2. Correcciones Realizadas

1. **`PatataReleaseNotesParser.java`**:
   - Implementado `openTrustedImageConnectionWithRedirects(initialUrl, cancelled)` con `setInstanceFollowRedirects(false)`, `MAX_IMAGE_REDIRECTS = 5`, `Set<String> visited` contra bucles, resolución de `Location` relativo/absoluto y validación en cada salto mediante `PatataUpdateManager.isTrustedGitHubHttpsUrl(...)`.
   - Validado que `BitmapFactory.decodeByteArray` produzca dimensiones `> 0` dentro del límite de `6 MB`.
   - Restringidos `MD_IMAGE_LINE`, `MD_LINK_OR_BOLD_OR_CODE` y `appendClickableUrl` mediante `isSafeHttpsUrl(url)` exclusivamente a `https://` válido, rechazando `http://`, `javascript:`, `intent:`, `file:`, `content:` y URLs malformadas.
2. **`PatataSettingsActivity.java`**:
   - Añadida bandera `pendingOpenModalAfterCheck`, activada únicamente al pulsar `ITEM_UPDATE_CHECK`.
   - `onUpdateStateChanged(state)` consume la bandera una sola vez al salir de `CHECKING`, evitando reaperturas involuntarias tras cerrar el diálogo o volver del instalador del sistema.
3. **`PatataUpdateManager.java`**:
   - `startDownload()` ejecuta `verifyApkFile(partFile, info)` sobre `partFile` **antes** de `partFile.renameTo(targetFile)`, comprobando `cancelRequested.get() || gen != downloadGeneration.get()` antes y después de verificar y renombrar, de modo que nunca quede un `targetFile` sin verificar ni se borre un APK previo válido.
4. **`PatataUpdateDialog.java` + `strings.xml` + `values-es/strings.xml`**:
   - Externalizados los 7 nuevos recursos (`PatataUpdateSubAvailable`, `PatataUpdateSubDownloading`, `PatataUpdateSubVerifying`, `PatataUpdateSubReady`, `PatataUpdateSubPermission`, `PatataUpdateErrorSha256`, `PatataUpdateErrorGeneric`) en inglés y español.
   - `cardView.onMeasure` usa `MeasureSpec.getSize(widthMeasureSpec)` / `heightMeasureSpec` cuando `MeasureSpec.getMode != UNSPECIFIED`, manteniendo límites adaptables para móviles, tablets y Samsung DeX.

---

## 3. Archivos Modificados

- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataReleaseNotesParser.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateManager.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataUpdateDialog.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
- `TMessagesProj/src/main/res/values/strings.xml`
- `TMessagesProj/src/main/res/values-es/strings.xml`
- `docs/research/PatataGram_InApp_Updater/05_IMPLEMENTATION_REPORT.md`
- `docs/research/PatataGram_InApp_Updater/08_FINAL_FIX_REPORT.md`

---

## 4. Comprobaciones de Seguridad y Verificación Estática

- Verificado que no queda `setInstanceFollowRedirects(true)` ni `http://` en `PatataReleaseNotesParser.java`.
- Conservadas íntegras todas las comprobaciones de `PatataUpdateManager` (HTTPS, hosts GitHub, `assetSize`, SHA-256, `packageName`, `minSdkVersion`, anti-downgrade y certificado de firma SHA-256).
- `git diff --check` sin errores de formato ni conflictos.

---

## 5. Problemas P3 Pendientes

Los 3 puntos **P3** de la auditoría (`State.PAUSED` en desuso como alias compatible, `cardGlass.setShadowEnabled(false)` / limpieza explícita de `SmoothProgressBar.animator` en `PatataUpdateDialog`, y nota documental en `03`/`04` sobre redirecciones de imágenes) se mantienen documentados como mejoras menores no bloqueantes.

---

## 6. Pruebas Manuales Pendientes

- Compilación Debug manual y pruebas físicas en Samsung Galaxy S20 FE y tablet / Samsung DeX:
  - Diálogo Frosted Glass con y sin imagen promocional en claro/oscuro.
  - Descarga con barra de progreso, cancelación durante descarga/verificación y reapertura del diálogo.
  - Cierre con `Later` / `Remind Me Later` comprobando que no se reabre automáticamente.
  - Flujo de permiso `ACTION_MANAGE_UNKNOWN_APP_SOURCES` e instalador nativo.
