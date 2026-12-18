# 02 — Informe de Implementación: Eliminación de Redirección Automática a «Alertas en pantalla completa»

**Fecha:** 2026-12-17  
**Rama:** `yulexgram-dev`  
**Opción implementada:** Opción B (retirar la solicitud automática de `USE_FULL_SCREEN_INTENT` en `DialogsActivity.onResume()`).

---

## 1. Causa Raíz Confirmada

En `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`, dentro de `onResume()` (líneas 7258-7280 previas), existía una comprobación automática heredada de Telegram Android 13.0.2:
- Evaluaba `Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE` (Android 14+) y `!notificationManager.canUseFullScreenIntent()`.
- Cuando el acceso especial no estaba concedido y `"askedAboutFSILockscreen"` era `false`, mostraba `R.string.PermissionFSILockscreen` con un botón positivo que abría `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` **sin** marcar `"askedAboutFSILockscreen" = true`.

---

## 2. Código Retirado y Motivo

En `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`:
- Retirado `import android.app.NotificationManager;` (quedó sin uso en la clase).
- Retirada la variable local `notificationManager` en `onResume()`.
- Retirado el bloque `else if (folderId == 0 && communityId == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !notificationManager.canUseFullScreenIntent())` completo (diálogo + `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`).

Las demás comprobaciones de permisos y sugerencias en `DialogsActivity.onResume()` (`POST_NOTIFICATIONS`, `READ_CONTACTS`, `WRITE_EXTERNAL_STORAGE`, `askedAboutMiuiLockscreen`, `showFiltersHint()`, `showNextSupportedSuggestion()`) permanecen intactas. `SettingsActivity.java:1620` (`.remove("askedAboutFSILockscreen")`) no se modificó al estar fuera del archivo autorizado y resultar inocuo.

---

## 3. Comportamiento Esperado Después de la Corrección

- PatataGram **no** mostrará el diálogo ni redirigirá automáticamente a «Alertas en pantalla completa» al iniciar, al reanudar ni después de actualizar a una nueva versión.
- **Flujos VoIP intactos:** `AndroidManifest.xml` conserva `android.permission.USE_FULL_SCREEN_INTENT`, y `VoIPService.java`, `VoIPPreNotificationService.java` y `VoIPGroupNotification.java` conservan intactas sus llamadas a `setFullScreenIntent()`.

---

## 4. Archivos Modificados y Verificaciones

- **Único archivo de producción modificado:** `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` (`-24` líneas).
- **Verificaciones estáticas realizadas:**
  - `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` y `canUseFullScreenIntent` en `DialogsActivity.java`: `0` coincidencias.
  - `VoIPService.java`, `VoIPPreNotificationService.java`, `VoIPGroupNotification.java` y `AndroidManifest.xml` (`USE_FULL_SCREEN_INTENT`): sin modificaciones.
  - `git diff --check`: salida con código `0`.

## 5. Diff Resumido

```diff
-import android.app.NotificationManager;
...
-        final NotificationManager notificationManager = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
...
-        } else if (folderId == 0 && communityId == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !notificationManager.canUseFullScreenIntent()) {
-            ...
-            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
-            ...
-        }
```

## 6. Limitaciones

- No se realizaron compilaciones Gradle ni pruebas físicas en dispositivo; el usuario compilará y validará manualmente en dispositivo Android 14+.
