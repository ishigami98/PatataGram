# 02 — Auditoría de Licencias

`VERIFICADO` Inspección directa de `LICENSE`, cabeceras de los archivos de `sKernelSU` y catálogos públicos de `miuix` y `Kyant0/AndroidLiquidGlass`.

---

## 1. Licencias Identificadas

| Componente / Repositorio | Licencia | Compatibilidad con PatataGram (`GPL-2.0-only`) | Decisión |
|---|---|---|---|
| `doubledashdot/sKernelSU` (Manager) | **GPL-3.0-or-later** | **INCOMPATIBLE** (`GPL-2.0-only` no puede enlazar ni incorporar código `GPL-3.0`) | Prohibido copiar código, clases o shaders. |
| `compose-miuix-ui/miuix` (`miuix-ui`, `miuix-blur`, `miuix-glass`, etc.) | **Apache License 2.0** | **INCOMPATIBLE** (según FSF, Apache 2.0 es incompatible con GPLv2 por sus cláusulas de patentes/indemnización) | Prohibido añadir como dependencia o copiar código. |
| `Kyant0/AndroidLiquidGlass` (`Backdrop`) | **Apache License 2.0** | **INCOMPATIBLE** con `GPL-2.0-only` | Prohibido añadir como dependencia o copiar código/shaders. |
| `androidx.dynamicanimation:dynamicanimation:1.0.0` | **Apache License 2.0** (AndroidX) | Ya presente en `TMessagesProj/build.gradle:48` (dependencia base de Telegram) | Reutilizable en PatataGram. |

---

## 2. Conclusión Legal

PatataGram debe implementar todas las características visuales inspiradas en sKernelSU mediante **código 100% original (clean-room)** escrito en Java / Android Views / AGSL sobre `blur3` y `GlassEngine`, manteniendo intacta la licencia `GPL-2.0-only` de Telegram Android.
