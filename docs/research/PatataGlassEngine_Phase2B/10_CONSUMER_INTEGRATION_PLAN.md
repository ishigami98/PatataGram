# 10 — Plan de Superficies y Consumidores

**Regla de diseño:** Mantener captura compartida del fondo donde exista y **no** aplicar refracción AGSL a cada burbuja o celda individual de `RecyclerListView`.

---

## 1. Asignación Recomendada por Tipo de Superficie

| Superficie / Consumidor | Estado Actual | Perfil en Modo `FULL` | Perfil en Modo `FROST` | Perfil en Modo `TINT` | Estrategia de Captura |
|---|---|---|---|---|---|
| **ActionBar** (`ActionBar.java`) | `blur3` + AGSL | `FULL` | `FROST` | `TINT` | Captura compartida de la lista subyacente (`k = 1` o `2`). |
| **Barra de navegación inferior** (`MainTabsActivity`) | `blur3` + AGSL | `FULL` | `FROST` | `TINT` | Compone `getGlassSource()` de las pestañas activas. |
| **Barra de entrada del chat** (`ChatActivityEnterView` / `ChatInputViewsContainer`) | `blur3` + AGSL | `FULL` | `FROST` | `TINT` | Captura compartida de `ChatActivity` (`contentView::drawList`, `k = 2` en 120Hz/tablet). |
| **Botones flotantes del chat** (`ChatActivityBlurredRoundButton`, etc.) | `blur3` + AGSL | `FULL` | `FROST` | `TINT` | Reutilizan la misma captura compartida fusionada por `GlassPositionsMerger`. |
| **Selector de emojis / stickers** (`EmojiView`) | `blur3` + `GlassEngine` | `FULL` (o `FROST` en 120Hz si hay caída) | `FROST` | `TINT` | Captura parcial de `emojiGridView` / `stickersGridView`. |
| **Popups y menús contextuales** (`ItemOptions`, `ScrimOptions`, `ActionBarPopupWindow`) | `makeGlobalBlurBitmap` (CPU) | **`SnapshotBackdrop` + `FROST`/`FULL`** | **`SnapshotBackdrop` + `FROST`** | `TINT` | **Captura única (`SnapshotBackdrop`)** al abrir el menú; cero re-captura mientras está abierto. |
| **Diálogos** (`AlertDialog`, `BottomSheet`) | `makeGlobalBlurBitmap` / sólido | `SnapshotBackdrop` + `FROST` | `SnapshotBackdrop` + `FROST` | `TINT` | No requieren refracción continua; `FROST` estático ofrece mejor legibilidad de texto. |
| **Paneles de configuración** (`PatataSettingsActivity`, `SettingsActivity`) | `blur3` en ActionBar/Tabs | `FULL` / `FROST` en barras | `FROST` en barras | `TINT` | Solo barras superior/inferior; las celdas de ajustes nunca llevan blur individual. |
| **Burbujas de mensajes / celdas de chat** | Fondo sólido/gradiente | **Sin Glass/Blur** | **Sin Glass/Blur** | **Sin Glass/Blur** | Prohibido aplicar refracción por celda (evita explosión de `RenderNode` y overdraw). |
