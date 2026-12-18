# 07 — Auditoría Técnica Final: PatataGram In-App Updater

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`  
**Veredicto:** **APROBADO CON OBSERVACIONES**

---

## 1. Resumen Ejecutivo

Se ha realizado una auditoría técnica independiente y de solo lectura sobre la implementación del actualizador in-app de PatataGram antes de la primera compilación manual.

- **Problemas P0 (críticos / seguridad):** **0**
- **Problemas P1 (funcionales graves):** **2**
- **Problemas P2 (moderados):** **4**
- **Problemas P3 (menores / visuales / documentación):** **3**

La arquitectura general separa correctamente lógica (`PatataUpdateManager`), metadatos (`PatataUpdateInfo`), parseo seguro (`PatataReleaseNotesParser`) y presentación modal (`PatataUpdateDialog`), conservando todas las verificaciones criptográficas y de paquete previas. Es seguro compilar Debug para pruebas iniciales, aunque se recomienda corregir los 2 hallazgos **P1** antes de dar por cerrado el flujo.

---

## 2. Archivos Inspeccionados

- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateInfo.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataUpdateManager.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/updater/PatataReleaseNotesParser.java`
- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/ui/PatataUpdateDialog.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java`
- `TMessagesProj/src/main/AndroidManifest.xml`
- `TMessagesProj/src/main/res/xml/provider_paths.xml`
- `TMessagesProj/src/main/res/values/strings.xml`
- `TMessagesProj/src/main/res/values-es/strings.xml`
- `docs/research/PatataGram_InApp_Updater/01_CURRENT_UPDATE_SYSTEM_AUDIT.md` .. `06_VALIDATION_MATRIX.md`

---

## 3. Arquitectura Real Encontrada

- **Singleton `PatataUpdateManager`**: ejecuta red y verificación en un `ExecutorService` de un solo hilo (`PatataUpdateWorker`) y notifica `Listener` en el hilo UI vía `AndroidUtilities.runOnUIThread`.
- **`PatataUpdateInfo`**: modelo inmutable con `promoImageUrl`, `commitSha` y `publishedAt` opcionales.
- **`PatataReleaseNotesParser`**: convierte Markdown en `SpannableStringBuilder` sin WebView ni HTML, y descarga la imagen promocional en `Utilities.globalQueue`.
- **`PatataUpdateDialog`**: `Dialog` centrado con `PatataLiquidGlassDrawable` (`SurfacePreset.DIALOG`, `frostedBlurMode = true`), barra de progreso animada, `ScrollView` central y botones fijos.
- **Integración**: `PatataSettingsActivity` (`SCREEN_UPDATES`) lanza `PatataUpdateDialog`; `LaunchActivity.onResume()` delega en `PatataUpdateManager.onHostActivityResumed(this)`.

---

## 4. Auditoría de Máquina de Estados

Estados definidos en `PatataUpdateManager.State`:
`IDLE`, `CHECKING`, `UP_TO_DATE`, `UPDATE_AVAILABLE`, `DOWNLOADING`, `VERIFYING`, `PAUSED`, `READY_TO_INSTALL`, `WAITING_FOR_PERMISSION`, `INSTALLING`, `CANCELLED`, `ERROR`.

- **Transiciones válidas verificadas:**
  - `IDLE/UP_TO_DATE/ERROR` → `CHECKING` → `UP_TO_DATE` | `UPDATE_AVAILABLE` | `READY_TO_INSTALL` (si ya existe APK válido en caché) | `ERROR`.
  - `UPDATE_AVAILABLE/CANCELLED/ERROR` → `DOWNLOADING` → `VERIFYING` → `READY_TO_INSTALL` | `ERROR` | `CANCELLED`.
  - `READY_TO_INSTALL` → `WAITING_FOR_PERMISSION` (si falta permiso) o `INSTALLING` (si hay permiso).
  - `WAITING_FOR_PERMISSION` → `INSTALLING` (al regresar en `onHostActivityResumed` con permiso concedido).
  - `INSTALLING` → `READY_TO_INSTALL` (al regresar en `onHostActivityResumed`).
- **Observaciones:**
  - `PAUSED` nunca es emitido por `PatataUpdateManager` (fue reemplazado por `CANCELLED`); queda como estado muerto compatible en UI (**P3**).
  - No existe ninguna ruta que permita instalar sin superar `verifyApkFile`.

---

## 5. Auditoría de Concurrencia

- `downloadGeneration` (`AtomicInteger`) se incrementa en cada `startDownload()` y `cancelDownload()`.
- Los callbacks de progreso, verificación, error y finalización comprueban `gen == downloadGeneration.get()`.
- No pueden ejecutarse dos descargas simultáneas (`startDownload()` bloquea si `state == DOWNLOADING || VERIFYING || CHECKING` y `executor` es single-thread).
- Todas las notificaciones a `Listener` se despachan al hilo UI.
- **Observación:** en `startDownload()`, si se cancela justo mientras `verifyApkFile(targetFile, info)` corre tras el `partFile.renameTo(targetFile)`, `targetFile` queda en disco aunque `gen != downloadGeneration.get()` impide marcar `READY_TO_INSTALL`; `checkForUpdates()` vuelve a validar `verifyApkFile` antes de usarlo, por lo que no hay riesgo de instalar un APK inválido (**P2**).

---

## 6. Auditoría de Cancelación

- `cancelDownload()` activa `cancelRequested`, incrementa `downloadGeneration`, desconecta `activeDownloadConn` en el executor y transiciona inmediatamente a `CANCELLED` poniendo `downloadProgress = 0` y `downloadedBytes = 0`.
- El bucle de lectura comprueba `cancelRequested.get() || gen != downloadGeneration.get()` y elimina `partFile` antes de salir, incluyendo en el bloque `catch`.
- Un APK previamente verificado no se borra al cancelar una descarga nueva mientras no se haya llegado al paso de reemplazo.

---

## 7. Auditoría de Seguridad

Todas las comprobaciones previas permanecen intactas:
1. HTTPS obligatorio y hosts confiables (`github.com`, `api.github.com`, `*.githubusercontent.com`) en `checkForUpdates` y en cada salto de `openTrustedConnectionWithRedirects` (`MAX_REDIRECTS = 5`).
2. Comprobación de `assetSize` exacto.
3. Verificación SHA-256 durante la descarga cuando `expectedSha256` está presente.
4. `PackageManager.getPackageArchiveInfo` para integridad del APK.
5. Validación de `packageName` y bloqueo en Debug (`DEBUG_BUILD_MISMATCH`).
6. Validación de `minSdkVersion <= Build.VERSION.SDK_INT`.
7. Protección anti-downgrade por `versionCode` y `versionName`.
8. Comparación de certificados SHA-256 con la app instalada.

---

## 8. Auditoría del Parser Markdown (`PatataReleaseNotesParser`)

- No interpreta HTML ni usa `WebView`.
- Soporta encabezados (`#`, `##`, `###`), listas (`- `, `* `), negritas (`**`), código en línea (`` ` ``), bloques (```` ``` ````), enlaces `[texto](url)`, URLs desnudas y acortamiento de `/commit/` y `/actions/runs/`.
- Rechaza esquemas `javascript:`, `intent:`, `file:`, `content:` (solo crea `ClickableSpan` para `https://` y `http://` y abre con `Browser.openUrl`).
- **Hallazgo P1 en carga de imagen:** `loadPromoImageAsync` comprueba `isTrustedGitHubHttpsUrl(url)` al inicio, pero llama a `conn.setInstanceFollowRedirects(true)`, permitiendo que una redirección HTTP lleve a un host externo o HTTP no validado.
- Límite de imagen: `6 MB` en `ByteArrayOutputStream` y submuestreo `inSampleSize` a `<= 1200x800`.

---

## 9. Auditoría del Diálogo (`PatataUpdateDialog`)

- Estados `UPDATE_AVAILABLE`, `DOWNLOADING`, `VERIFYING`, `READY_TO_INSTALL`, `WAITING_FOR_PERMISSION`, `ERROR` y `CANCELLED` muestran controles coherentes y mantienen botones inferiores fijos fuera del `ScrollView`.
- Backdrop Frosted Glass usa `PatataLiquidGlassDrawable` (`SurfacePreset.DIALOG`, `frostedBlurMode = true`) con `resolveSafeCrossWindowBackdropSource(this)` y limpieza en `onDetachedFromWindow()`, sin riesgo de captura circular.
- `setCancelable(false)` y `setCanceledOnTouchOutside(false)` durante `DOWNLOADING` y `VERIFYING`.
- **Hallazgos:**
  - Subtítulos de estado y algunos mensajes de error están escritos directamente en inglés en `PatataUpdateDialog.java` sin recurso en `strings.xml` / `values-es/strings.xml` (**P2**).
  - `onMeasure` usa `AndroidUtilities.displaySize` en lugar de `MeasureSpec.getSize(...)`, subóptimo en Samsung DeX / ventanas redimensionables (**P2**).
  - `cardView.setClipToOutline(true)` recorta la sombra exterior por defecto de `PatataLiquidGlassDrawable` si no se desactiva `setShadowEnabled(false)`, y `SmoothProgressBar.animator` / `promoImageView` bitmap no se liberan explícitamente en `onDetachedFromWindow` (**P3**).

---

## 10. Auditoría de Instalación

- `AndroidManifest.xml` declara `REQUEST_INSTALL_PACKAGES` y `androidx.core.content.FileProvider` con `${applicationId}.provider` y `@xml/provider_paths` (`<files-path name="cache" path="/cache/"/>`).
- El APK se almacena en `ctx.getFilesDir()/cache/patatagram_update.apk`, acotado estrictamente a ese directorio.
- Flujo completo: verificación → `canRequestPackageInstalls` → `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` → `onHostActivityResumed` → `FileProvider.getUriForFile` + `Intent.ACTION_VIEW` con `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK`.

---

## 11. Auditoría del Ciclo de Vida

- `PatataUpdateDialog` registra/limpia `PatataUpdateManager.Listener` en `onStart()`/`onStop()` y cancela la descarga de imagen en `onStop()`.
- `LaunchActivity.onResume()` invoca `PatataUpdateManager.getInstance().onHostActivityResumed(this)`.
- **Hallazgo P1 en `PatataSettingsActivity.onUpdateStateChanged`:** si el usuario cierra el diálogo con `Later` / `Remind Me Later` mientras permanece en `SCREEN_UPDATES`, cualquier evento posterior `UPDATE_AVAILABLE` o `READY_TO_INSTALL` (por ejemplo al volver del instalador del sistema) vuelve a abrir `PatataUpdateDialog` automáticamente sin petición del usuario.
- Si Android destruye el proceso durante una descarga, la descarga se interrumpe (esperado en ausencia de `ForegroundService`) y al reabrir queda `.part` en caché que será reemplazado o ignorado en el siguiente intento.

---

## 12. Compatibilidad

- **Android 8.0+ / API 31+ / API 33+ / Android 16 (deducido estáticamente):** `canRequestPackageInstalls` y `ACTION_MANAGE_UNKNOWN_APP_SOURCES` protegidos con `Build.VERSION_CODES.O`; `PatataLiquidGlassDrawable` usa fallback de blur/sólido en versiones anteriores a API 33.
- **Tablets / Samsung DeX / ventanas redimensionables (deducido estáticamente):** limitado al ancho máximo `400dp`, pero `onMeasure` debería usar `MeasureSpec.getSize` en lugar de `displaySize` en modo ventana libre.
- **Tema claro y oscuro:** usa claves de tema de diálogo (`Theme.key_dialogTextBlack`, `Theme.key_dialogTextGray3`, `Theme.key_dialogTextBlue2`) y `PatataLiquidGlassEngine` adaptativo.

---

## 13. Problemas Encontrados

### P1 — Funcionales graves
1. **`PatataReleaseNotesParser.loadPromoImageAsync` no valida redirecciones HTTP**
   - **Archivo:** `PatataReleaseNotesParser.java` (`loadPromoImageAsync`, línea 211)
   - **Descripción:** usa `conn.setInstanceFollowRedirects(true)` en lugar de seguir y validar cada salto con `PatataUpdateManager.isTrustedGitHubHttpsUrl`.
   - **Escenario:** un enlace de imagen en notas de release redirige a un host externo o HTTP plano.
   - **Consecuencia:** fuga de IP/petición a un servidor no confiable fuera de GitHub.
   - **Solución recomendada:** desactivar redirecciones automáticas y validar cada `Location` con `isTrustedGitHubHttpsUrl` (igual que `openTrustedConnectionWithRedirects`).

2. **Reapertura automática no deseada del diálogo en `PatataSettingsActivity.onUpdateStateChanged`**
   - **Archivo:** `PatataSettingsActivity.java` (`onUpdateStateChanged`, líneas 206-215)
   - **Descripción:** abre `PatataUpdateDialog` siempre que `state` pasa a `UPDATE_AVAILABLE` o `READY_TO_INSTALL` en `SCREEN_UPDATES`, incluso si el usuario ya cerró el diálogo o regresa de cancelar el instalador del sistema.
   - **Escenario:** usuario pulsa `Later` o cancela el instalador nativo tras haber cerrado el diálogo.
   - **Consecuencia:** el diálogo reaparece sin interacción explícita.
   - **Solución recomendada:** abrir automáticamente solo tras una comprobación manual explícita (`pendingOpenModalAfterCheck = true` al pulsar `ITEM_UPDATE_CHECK`), o al pulsar `ITEM_UPDATE_AVAILABLE` / `ITEM_UPDATE_ACTION`.

### P2 — Moderados
1. **Textos del modal `PatataUpdateDialog` codificados en inglés:** subtítulos y mensajes de `SHA256_MISMATCH` / `Update error` están en cadenas literales en `PatataUpdateDialog.java` en vez de `strings.xml` y `values-es/strings.xml`.
2. **Dimensiones en ventana redimensionable / DeX:** `PatataUpdateDialog` (`cardView.onMeasure`) consulta `AndroidUtilities.displaySize` en lugar de `MeasureSpec.getSize(widthMeasureSpec)` / `heightMeasureSpec`.
3. **Archivo `targetFile` residual si se cancela justo durante `VERIFYING`:** en `PatataUpdateManager.startDownload()`, si `cancelDownload()` ocurre durante `verifyApkFile` tras el `renameTo`, `targetFile` queda en caché hasta la próxima comprobación (aunque `checkForUpdates()` lo revalida antes de usarlo).
4. **Enlaces `http://` permitidos en Markdown:** `PatataReleaseNotesParser.appendClickableUrl` acepta `http://` además de `https://`. Conviene restringir a `https://`.

### P3 — Menores / Limpieza
1. Estado `State.PAUSED` en `PatataUpdateManager` ya no es emitido en ejecución (reemplazado por `State.CANCELLED`).
2. `PatataUpdateDialog` no llama a `cardGlass.setShadowEnabled(false)` ni limpia `SmoothProgressBar.animator` / `promoImageView` bitmap al destruir la vista.
3. Los documentos `03` y `04` asumían validación completa de redirecciones también en imágenes, sin señalar el `setInstanceFollowRedirects(true)` de `PatataReleaseNotesParser`.

---

## 14. Riesgos Potenciales

- Restricciones de fabricante (Samsung Auto Blocker) pueden bloquear el instalador nativo aunque `REQUEST_INSTALL_PACKAGES` esté concedido (limitación del sistema).
- Sin `ForegroundService`, una descarga larga en segundo plano puede ser terminada por el sistema si el usuario abandona la app.

---

## 15. Pruebas Manuales Pendientes en Dispositivo Real

- Comprobación de actualización con Release real en GitHub (con y sin imagen promocional).
- Descarga completa con barra de progreso y tamaños reales.
- Cancelación durante `DOWNLOADING` y reinicio posterior de descarga.
- Flujo completo de permiso `ACTION_MANAGE_UNKNOWN_APP_SOURCES` (conceder y rechazar) y retorno a `LaunchActivity`.
- Invocación del instalador nativo (`Update this app?`).
- Apariencia Frosted Glass en modo claro, modo oscuro, tablet y Samsung DeX.

---

## 16. Recomendación Final

**APROBADO CON OBSERVACIONES.**  
Es seguro proceder a la compilación Debug para verificar compilación y layout, recomendando aplicar las correcciones **P1** (validación de redirecciones en imágenes y bandera `pendingOpenModalAfterCheck` en `PatataSettingsActivity`) y las traducciones **P2** antes de las pruebas funcionales completas.
