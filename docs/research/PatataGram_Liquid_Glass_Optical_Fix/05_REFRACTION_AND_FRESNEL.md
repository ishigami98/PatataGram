# 05 — Refraction and Fresnel

## 1. Corrección de refracción periférica en `liquid_glass_shader.agsl`
- Se reemplazó `/ max(-refract_vec.z, 0.05)` por `(h + 2.4 * thickness) / max(-refract_vec.z, 0.25)` con factor `0.42`, evitando que el ángulo rasante en el borde dispare desplazamientos de cientos de píxeles hacia el borde de la textura.
- La normal combina `edgeGrad` (en la banda `thickness`) con `domeGrad` suave en el interior, manteniendo continuidad óptica entre la zona de lupa central y el bisel refractivo.

## 2. Fresnel, especular, sombra interna y dispersión
- `rimZone = smoothstep(-thickness * 1.15, -0.5, sd)` concentra Fresnel y el doble lóbulo especular en el bisel.
- La dispersión cromática (`dispersion_intensity`) solo actúa en el borde (`edgeDispWeight = n_cos`) con paso acotado `0.24`, manteniendo nítido el centro de la lupa.
