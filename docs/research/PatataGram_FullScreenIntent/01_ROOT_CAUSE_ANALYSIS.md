# 01 — Análisis de Causa Raíz: Redirección a «Alertas en pantalla completa»

**Proyecto:** PatataGram  
**Rama:** `yulexgram-dev`  
**Tipo:** Investigación exclusivamente de solo lectura (sin modificaciones en código de producción).

---

## A. Resumen Ejecutivo

PatataGram conserva heredado de Telegram Android 13.0.2 un aviso automático dentro de `DialogsActivity.onResume()` (`DialogsActivity.java:7258-7280`) que comprueba `Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE` (Android 14+) y `!notificationManager.canUseFullScreenIntent()`. Cuando el permiso especial no está concedido y la preferencia `"askedAboutFSILockscreen"` vale `false`, la aplicación muestra el diálogo `PermissionFSILockscreen` cuyo botón positivo abre `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` («Alertas en pantalla completa»).

**Causa clave de la repetición:** el botón positivo (`PermissionOpenSettings`) **no marca `"askedAboutFSILockscreen" = true`**, ni tampoco lo hace el cierre por botón Atrás/toque externo. Si el usuario pulsa «Abrir Ajustes» y vuelve sin conceder el acceso (o si la actualización/instalación mantiene `canUseFullScreenIntent() == false`), vuelve a dispararse en el siguiente `onResume()`. Adicionalmente, ni `PatataUpdateManager`, ni `PatataUpdateDialog`, ni `LaunchActivity` invocan directamente `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` ni reinician `"askedAboutFSILockscreen"`.

---

## B. Referencias Encontradas

| Archivo | Línea | Referencia | Función |
|---|---:|---|---|
| `TMessagesProj/src/main/AndroidManifest.xml` | 61 | `android.permission.USE_FULL_SCREEN_INTENT` | Declaración del permiso |
| `TMessagesProj/config/debug/AndroidManifest.xml` | 18 | `android.permission.USE_FULL_SCREEN_INTENT` | Declaración variante Debug |
| `TMessagesProj/config/release/AndroidManifest.xml` | 18 | `android.permission.USE_FULL_SCREEN_INTENT` | Declaración variante Release |
| `TMessagesProj/build.gradle` | 139 | `targetSdkVersion 36` | SDK objetivo del módulo librería |
| `TMessagesProj_App/build.gradle` | 200 | `targetSdkVersion 36` | SDK objetivo del APK final |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 7258 | `notificationManager.canUseFullScreenIntent()` | Comprobación en `onResume()` |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 7262 | `getBoolean("askedAboutFSILockscreen", false)` | Control de aviso previo |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 7267 | `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` | Única creación del Intent de ajustes |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 7271 | `getParentActivity().startActivity(intent)` | Lanzamiento de «Alertas en pantalla completa» |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 7277 | `putBoolean("askedAboutFSILockscreen", true)` | Solo en botón negativo «Ahora no» |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 1620 | `remove("askedAboutFSILockscreen")` | Limpieza manual al restablecer sugerencias |
| `TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPService.java` | 5280 | `builder.setFullScreenIntent(..., true)` | Uso legítimo en llamadas VoIP |
| `TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPPreNotificationService.java` | 245 | `builder.setFullScreenIntent(..., true)` | Uso legítimo en pre-notificación de llamada |
| `TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPGroupNotification.java` | 284 | `builder.setFullScreenIntent(..., true)` | Uso legítimo en llamadas grupales |

---

## C. Flujo de Ejecución

1. El usuario actualiza PatataGram (por ejemplo mediante APK de GitHub Releases / instalador nativo) y abre `LaunchActivity`.
2. `LaunchActivity` muestra el fragmento principal `DialogsActivity` (`folderId == 0`, `communityId == 0`).
3. En `DialogsActivity.onResume()` (`DialogsActivity.java:7258`):
   - Se evalúa `Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE` (Android 14+) y `!notificationManager.canUseFullScreenIntent()`.
   - Si es `true`, comprueba `MessagesController.getGlobalNotificationsSettings().getBoolean("askedAboutFSILockscreen", false)` (`DialogsActivity.java:7262`).
   - Si vale `false`, muestra el `AlertDialog` con `R.string.PermissionFSILockscreen`.
4. Al pulsar `R.string.PermissionOpenSettings`, se lanza `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` apuntando a `package:org.telegram.messenger.patatagram` («Alertas en pantalla completa»).
5. `PatataUpdateManager` y `PatataUpdateDialog` únicamente usan `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (para instalar el APK) e `Intent.ACTION_VIEW` con `FileProvider`; no llaman a `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` ni tocan `"askedAboutFSILockscreen"`.

---

## D. Causa Raíz

1. **Disparador en inicio / reanudación (`DialogsActivity.onResume()`):** Telegram 13.0.2 ejecuta automáticamente la comprobación `!notificationManager.canUseFullScreenIntent()` al entrar en la lista principal de chats (`folderId == 0 && communityId == 0`) sin intervención del usuario.
2. **Persistencia incompleta de `"askedAboutFSILockscreen"`:** solo el botón negativo (`ContactsPermissionAlertNotNow`, línea 7277) guarda `"askedAboutFSILockscreen" = true`. Ni el botón positivo (`PermissionOpenSettings`, línea 7266) ni el cierre del diálogo guardan la preferencia, por lo que volver sin activar el permiso repite el flujo en cada `onResume()`.
3. **Relación con las actualizaciones:** el actualizador propio **no** provoca la redirección ni reinicia la preferencia. El síntoma ocurre tras actualizar porque en Android 14+ con `targetSdkVersion 36`, un APK instalado manualmente (sideload) o una actualización que no disponga del permiso especial concedido entra en `!notificationManager.canUseFullScreenIntent() == true`. Queda pendiente de verificación en dispositivo físico si el OEM/sistema concreto del tester muestra el diálogo previo o si algún comportamiento específico de su ROM influye al volver del instalador.

---

## E. Android 14+ (Comportamiento del Permiso)

- `TMessagesProj/build.gradle:139` y `TMessagesProj_App/build.gradle:200` configuran `targetSdkVersion 36` (Android 16).
- A partir de Android 14 (API 34, `UPSIDE_DOWN_CAKE`), `USE_FULL_SCREEN_INTENT` pasa a ser un acceso especial gestionado por el sistema (`NotificationManager.canUseFullScreenIntent()`).
- En instalaciones vía Google Play, la concesión automática depende de la categoría aprobada de la app; en instalaciones manuales (APK / sideload), el estado inicial o tras actualizar puede permanecer denegado (`false`) según la política del sistema y del fabricante, lo que activa la rama de `DialogsActivity.java:7258`.
- Declarar `USE_FULL_SCREEN_INTENT` en el Manifest y usar `setFullScreenIntent()` en `VoIPService` / `VoIPPreNotificationService` / `VoIPGroupNotification` es legítimo y necesario para llamadas entrantes a pantalla completa cuando el usuario concede el acceso.

---

## F. Solución Propuesta (Mínima y Segura)

- **Archivo objetivo:** `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` (bloque `lines 7258-7280`).
- **Cambio mínimo recomendado:**
  1. **Eliminar la comprobación/redirección automática en `DialogsActivity.onResume()`** (no mostrar ni abrir `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` al iniciar o tras actualizar).
  2. **Conservar intactos** `<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT"/>` en los manifests y todas las llamadas a `setFullScreenIntent()` en `VoIPService`, `VoIPPreNotificationService` y `VoIPGroupNotification`.
  3. **Opcional (si se desea mantener accesible para el usuario):** ofrecer la apertura voluntaria y contextual de `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` únicamente desde un ajuste manual (por ejemplo, en Ajustes de Notificaciones y Sonidos o ante una acción explícita en llamadas), nunca en `DialogsActivity.onResume()`. Si en el futuro se mostrara un aviso contextual, debe persistir `"askedAboutFSILockscreen" = true` tanto en «Abrir Ajustes» como en «Más tarde» / `OnDismiss`.
- **Riesgos a evitar:** no eliminar `USE_FULL_SCREEN_INTENT` del Manifest ni tocar `VoIPService` / `VoIPPreNotificationService` / `VoIPGroupNotification`, ya que rompería las llamadas entrantes a pantalla completa cuando el usuario sí tenga el permiso concedido.

---

## G. Pruebas de Regresión (Pendientes de Ejecución)

| Escenario | Resultado esperado | Estado |
|---|---|---|
| Instalación limpia | No abrir ajustes automáticamente | Pendiente |
| Inicio normal | No abrir ajustes | Pendiente |
| Actualización 1.2.2 → versión nueva | No abrir ajustes | Pendiente |
| Segundo inicio después de actualizar | No abrir ajustes | Pendiente |
| Permiso concedido | Mantener llamadas y notificaciones | Pendiente |
| Permiso denegado | No redirigir automáticamente | Pendiente |
| Usuario abre voluntariamente el ajuste | Abrir pantalla correspondiente | Pendiente |
| Notificación de llamada entrante | Comportamiento correcto según permisos disponibles | Pendiente |
