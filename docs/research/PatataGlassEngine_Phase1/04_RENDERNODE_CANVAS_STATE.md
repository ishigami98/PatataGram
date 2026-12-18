# 04 — Validación Forense: `BlurredBackgroundDrawableRenderNode` (Estado del Canvas)

**ID:** `PGE-P1-003`  
**Archivo:** `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawableRenderNode.java`  
**Método:** `updateDisplayList()` (líneas 103-156)  
**Clasificación:** **DEUDA TÉCNICA SIN BUG FUNCIONAL (P3)** | **Certeza:** `VERIFICADO`

---

## 1. Reconstrucción Completa del Ciclo de Grabación

```java
// BlurredBackgroundDrawableRenderNode.java:114-133
c = renderNodeFill.beginRecording();
c.save();
c.translate(-sL, -sT);
if (liquidGlassEffect != null && Build.VERSION.SDK_INT >= 33) {
    ...
    liquidGlassEffect.update(...);
}
source.draw(c, sL, sT, sR, sB);
c.save(); // <-- línea 132
renderNodeFill.endRecording();
```

Inmediatamente después (`líneas 136-155`), comienza otra grabación independiente en un `RenderNode` distinto (`renderNode`):
```java
c = renderNode.beginRecording();
...
renderNode.endRecording();
```

---

## 2. Contrato de `RenderNode` y `RecordingCanvas` (`VERIFICADO`)

Según el contrato de `android.graphics.RenderNode` (API 29+):
- `beginRecording()` devuelve un `RecordingCanvas` nuevo con una pila de estados limpia (save count inicial = 1) asociada exclusivamente a la display list en curso.
- `endRecording()` finaliza la display list del `RenderNode` y recicla/descarta el `RecordingCanvas`. Cualquier estado guardado en la pila interna del `RecordingCanvas` deja de existir al cerrarse la grabación.
- A diferencia de un `Canvas` compartido pasado en `View.onDraw(Canvas)`, un `RecordingCanvas` no se entrega a hermanos ni padres tras `endRecording()`.

---

## 3. Comprobación de Hipótesis

1. `c.save()` en línea 132 es un **error tipográfico evidente** (el autor quiso escribir `c.restore()` para emparejar el `c.save()` de la línea 115).
2. No afecta a la grabación actual (porque ya se ejecutó `source.draw(...)`).
3. No afecta a grabaciones posteriores (porque `endRecording()` cierra y descarta la pila del `RecordingCanvas`, y `renderNode.beginRecording()` usa otro `RenderNode`).
4. Genera únicamente una operación redundante mínima en la lista de comandos antes de cerrar.

---

## 4. Dictamen y Propuesta

- **Clasificación:** **DEUDA TÉCNICA SIN BUG FUNCIONAL (P3)**.
- **Propuesta mínima:** Sustituir `c.save();` por `c.restore();` en `BlurredBackgroundDrawableRenderNode.java:132` por simetría y limpieza, sin urgencia crítica.
