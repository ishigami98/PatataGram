# 02 — Downscaling Adaptativo en `DownscaleScrollableNoiseSuppressor`

**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/DownscaleScrollableNoiseSuppressor.java`

- Nuevo constructor `DownscaleScrollableNoiseSuppressor(PatataSurfaceType)` que habilita `adaptiveCapture = true`, conservando intactos el constructor por defecto y `(boolean simple, boolean allowNoiseSuppress)` (ej. `PremiumPreviewFragment(true, true)`).
- En `invalidateResultRenderNodes(IBlur3Capture, int width, int height)`:
  - Evalúa `PatataCapturePolicy.resolve(surfaceType, width, height)`.
  - Si `k` o `allowNoiseSuppress` cambian (p. ej. rotación o cambio de tamaño de ventana multi-window), reinicia `lastHash = 0` en los `SourcePart` para re-grabar limpiamente a la nueva escala.
- **Consumidores conectados con `PatataSurfaceType`:** `DialogsActivity`, `ChatActivity`, `EmojiView`, `SettingsActivity`, `ContactsActivity`, `CallLogActivity`, `ChannelAdminLogActivity`.
