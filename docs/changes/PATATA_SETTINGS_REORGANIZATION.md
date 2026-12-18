# PatataGram — Reorganización de Ajustes y Controles Independientes de Lista de Chats

**Proyecto:** PatataGram `1.2.2` (base Telegram Android `13.0.2`)  
**Rama:** `yulexgram-dev`

---

## 1. Estructura anterior vs nueva (`PatataSettingsActivity`)

### Estructura anterior (6 categorías)
1. **Apariencia:** Temas, Material You, Liquid Glass, Nieve navideña, **Ocultar historias**, Temas de chats, Estado de interfaz.
2. **Traducción:** Opciones de traducción.
3. **Transcripción de voz:** Opciones de transcripción y nota de voz a música.
4. **Privacidad y protección:** Modo fantasma, copiar/reenviar, capturas, usuarios bloqueados y **Mensajes eliminados**.
5. **Batería y segundo plano:** Deep Sleep y Optimizador de transferencias.
6. **Acerca de:** Información y créditos.

### Estructura nueva (7 categorías)
1. **Apariencia (`SCREEN_APPEARANCE`):** Modos visuales (Sistema, Twilight, Cotton Candy, Material You), Liquid Glass, Nieve navideña, Temas de chats y Estado de la interfaz.
2. **Chats y mensajes (`SCREEN_CHATS_MESSAGES`):**
   - *Lista de chats:* **Ocultar historias** (`ITEM_HIDE_STORIES`), **Ocultar chats archivados** (`ITEM_HIDE_ARCHIVED`).
   - *Mensajes eliminados:* Todas las preferencias y acciones de historial conservadas sin cambios lógicos.
3. **Traducción (`SCREEN_TRANSLATION`):** Opciones de traducción manual/continua y caché.
4. **Transcripción de voz (`SCREEN_VOICE_TRANSCRIPTION`):** Transcripción de voz, nota de voz a música y caché.
5. **Privacidad y seguridad (`SCREEN_PRIVACY`):** Modo fantasma, permitir copia/reenvío, capturas de pantalla y usuarios bloqueados en grupos.
6. **Batería y segundo plano (`SCREEN_BATTERY`):** Suspensión profunda (Deep Sleep) y Optimizador de transferencias.
7. **Acerca de (`SCREEN_ABOUT`):** Información de versión, base Telegram, dispositivo y créditos de Ishigami (`@ishigami98`).

---

## 2. Controles independientes en la lista de chats

### A. Ocultar historias (`KEY_HIDE_STORIES = "patata_hide_stories"`, predeterminado `false`)
- **Control en `DialogsActivity.updateStoriesVisibility(boolean)`:** si `PatataConfig.isHideStoriesEnabled()` es `true`, fuerza `onlySelfStories = false` y `newVisibility = false`, ocultando `dialogStoriesCell` (`View.GONE`) y eliminando su altura reservada sin alterar `StoriesController`, notificaciones ni historias en perfiles/grupos/canales.
- **Actualización en tiempo real:** `PatataSettingsActivity` publica `NotificationCenter.storiesUpdated` y `DialogsActivity.onResume()` llama a `updateStoriesVisibility(false)`.

### B. Ocultar chats archivados (`KEY_HIDE_ARCHIVED_CHATS = "patata_hide_archived_chats"`, predeterminado `false`)
- **Control en `DialogsActivity` y `DialogsAdapter`:**
  - `DialogsActivity.hasHiddenArchive()` devuelve `false` cuando `PatataConfig.isHideArchivedChatsEnabled()` es `true`, evitando reservar la fila oculta superior.
  - `DialogsActivity.getDialogsArray(...)` invoca `filterHiddenArchiveIfNeeded(...)` para omitir visualmente la fila `DialogObject.makeFolderDialogId(1)` (`TL_dialogFolder` de archivados) únicamente cuando `folderId == 0 && !onlySelect`, sin mutar `messagesController.getDialogs(0)` ni desarchivar chats.
  - `DialogsActivity.onSwiped(...)` protege el gesto de archivar mientras la fila está oculta para no intentar mostrarla ni duplicar elementos en `frozenDialogsList`.
  - `DialogsAdapter.LastEmptyView.onMeasure(...)` excluye `hasArchive` cuando la opción está activada.
- **Actualización en tiempo real:** `PatataSettingsActivity` publica `NotificationCenter.dialogsNeedReload`, y `DialogsActivity.onResume()` refresca el adaptador.

---

## 3. Archivos modificados

- `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`
- `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java`
- `TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsAdapter.java`
- `TMessagesProj/src/main/java/org/telegram/ui/PatataSettingsActivity.java`
- `TMessagesProj/src/main/res/values/strings.xml`
- `TMessagesProj/src/main/res/values-es/strings.xml`
- `docs/changes/PATATA_SETTINGS_REORGANIZATION.md` (nuevo)

---

## 4. Pruebas realizadas y pendientes

- **Realizado (estático):** revisión de `PatataConfig.java`, `DialogsActivity.java`, `DialogsAdapter.java`, `PatataSettingsActivity.java`, `strings.xml` / `values-es/strings.xml` y `git diff --stat`.
- **Pendiente (compilación y dispositivo físico):** compilar manualmente y validar los 8 escenarios de compatibilidad (ocultar solo historias, solo archivados, ambos, ninguno, persistencia tras reinicio, cambio de pestañas, llegada de historias nuevas y archivar/desarchivar chats mientras está oculto).
