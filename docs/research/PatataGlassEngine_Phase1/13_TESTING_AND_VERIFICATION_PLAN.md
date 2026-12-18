# 13 — Plan de Pruebas y Verificación

Todas las pruebas se ejecutarán en fases posteriores tras autorización y compilación manual del usuario.

---

## 1. Pruebas Unitarias / JVM o Robolectric

1. **`BlurredBackgroundSourceBitmapTest`:**
   - `beginRecording(120, 160)` → verificar `bitmap.getWidth() == 120` y `bitmap.getHeight() == 160`.
   - `beginRecording(120, 160, 2f)` → verificar `bitmap.getWidth() == 60`, `getHeight() == 80`, y que un relleno `(0, 0, 120, 160)` cubre exactamente `(0, 0, 60, 80)`.
   - Cambio solo de altura (`120x160` → `120x200`) → verificar nueva instancia de `Bitmap` con altura `200`.
2. **`GlassEngineLifecycleTest`:**
   - Registrar la misma `View` 10 veces → `viewPositionStates.size() == 1`.
   - Llamar `unregisterDrawable(view)` → `viewPositionStates.isEmpty()`.
   - Llamar `destroy()` → listas vacías y `rootView == null`.

---

## 2. Pruebas Visuales y de Integración en Dispositivo

| Caso | Pantalla / Escenario | Qué verificar |
|---|---|---|
| **V1** | `ChatActivity` con fondo `Drawable` personalizado (`WallpaperBitmapProvider`) | Sin estiramiento vertical del fondo tras `beginRecording(120, 160)` y alineación exacta tras `draw(...)`. |
| **V2** | `EmojiView` (cambio de tema en vivo / apertura repetida) | Bordes y botones glass sin duplicación de estados ni degradación tras 20 aperturas. |
| **V3** | `DialogsActivity` + `MainTabsActivity` | Transición de búsqueda, cambio de pestañas y scroll rápido con `Liquid Glass` activado/desactivado. |
| **V4** | `Tab S10 FE` (modo tablet dos columnas + split-screen) | Redimensionado de ventana sin artefactos ni desalineación de `sourceOffset`. |

---

## 3. Telemetría en Dispositivos Físicos (S20 FE y Tab S10 FE)

- `adb shell dumpsys gfxinfo org.telegram.messenger.patatagram framestats` (comparar `k = 1` vs `k = 2` y `allowNoiseSuppress` en scroll de `DialogsActivity` y `ChatActivity`).
- Captura de heap en Android Studio Profiler tras abrir/cerrar `ChatActivity` y `ChannelAdminLogActivity` 10 veces para confirmar 0 instancias retenidas de `BaseFragment` o `GlassEngine`.
