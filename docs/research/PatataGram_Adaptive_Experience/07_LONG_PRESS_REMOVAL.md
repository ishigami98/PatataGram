# 07 — Long Press Removal

## 1. Origen de los menús en la barra de navegación
En `MainTabsActivity.createView()` (líneas 320–323 originales), se asignaban listeners de pulsación larga directamente sobre los botones `GlassTabView`:
- `tabs[INDEX_CHATS].setOnLongClickListener(this::openFoldersSelector);`
- `tabs[INDEX_CONTACTS].setOnLongClickListener(this::openContactsSelector);`
- `tabs[INDEX_CALLS].setOnLongClickListener(this::openCallsSelector);`
- `tabs[INDEX_PROFILE].setOnLongClickListener(this::openAccountSelector);`

## 2. Cambio realizado
- Se eliminaron las cuatro asignaciones `setOnLongClickListener(...)` en `MainTabsActivity.java`.
- Se configuró explícitamente `tab.setOnLongClickListener(null)` y `tab.setLongClickable(false)` para cada `GlassTabView` de `tabs`.

## 3. Preservación de otros long-clicks
No se modificó ningún listener de pulsación larga en `DialogsActivity`, `ChatActivity`, `ChatMessageCell`, listas de archivos ni menús contextuales internos de Telegram.
