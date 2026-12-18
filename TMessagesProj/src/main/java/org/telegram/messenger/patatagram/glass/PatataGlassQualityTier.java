package org.telegram.messenger.patatagram.glass;

/**
 * Nivel efectivo de capacidades gráficas soportadas por el dispositivo para un perfil dado.
 */
public enum PatataGlassQualityTier {
    /** Superficie translúcida ligera sin captura ni blur GPU. */
    TIER_0_TINT,
    /** Desenfoque GPU por RenderEffect/RenderNode sin refracción AGSL (API 31+ o perfil FROST). */
    TIER_1_GPU_FROST,
    /** Pipeline completo con RuntimeShader AGSL (API 33+ y perfil FULL). */
    TIER_2_AGSL_LIQUID
}
