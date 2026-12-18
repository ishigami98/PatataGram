# 06 — Migración y Persistencia de Preferencias

**Archivo:** `TMessagesProj/src/main/java/org/telegram/messenger/patatagram/PatataConfig.java`

- Nueva clave persistente: `KEY_GLASS_PROFILE = "patata_glass_profile"` (almacena `"full"`, `"frost"` o `"tint"`).
- **Lógica de lectura y migración (`getGlassProfile()`):**
  1. Si `KEY_GLASS_PROFILE` existe → lee `String` (capturando `ClassCastException` ante corrupción) y resuelve con `PatataGlassProfile.fromStorageKey(raw, PatataGlassProfile.TINT)`.
  2. Si no existe, comprueba `KEY_LIQUID_GLASS_ENABLED`: `true` migra a `FULL`; `false` migra a `TINT`; guarda el resultado en `KEY_GLASS_PROFILE`.
  3. Si ninguna existe → retorna `TINT` (conservando el valor por defecto previo).
- **Compatibilidad bidireccional:**
  - `isLiquidGlassEnabled()` devuelve `isLiquidGlassSupported() && getGlassProfile() == PatataGlassProfile.FULL`.
  - `setLiquidGlassEnabled(enabled)` delega a `setGlassProfile(enabled ? FULL : TINT)`.
  - `syncLiquidGlassFromLiteMode(enabled)` sincroniza cambios desde `LiteModeSettingsActivity` sin sobrescribir `FROST` cuando `enabled == false`.
