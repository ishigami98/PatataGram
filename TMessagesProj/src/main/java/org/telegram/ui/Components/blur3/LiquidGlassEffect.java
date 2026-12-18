package org.telegram.ui.Components.blur3;

import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.patatagram.glass.PatataGlassConfig;
import org.telegram.messenger.patatagram.glass.PatataGlassDiagnostics;

@RequiresApi(api = 33)
public class LiquidGlassEffect {

    private static final float GEOMETRY_EPSILON_PX = 0.25f;
    private static final float OPTICAL_EPSILON = 0.001f;

    private final RenderNode node;
    private final RuntimeShader shader;
    private RenderEffect effect;
    private boolean initialized;

    public LiquidGlassEffect(RenderNode node) {
        this.node = node;
        final String code = AndroidUtilities.readRes(R.raw.liquid_glass_shader);
        shader = new RuntimeShader(code);
        node.setRenderEffect(effect = RenderEffect.createRuntimeShaderEffect(shader, "img"));
    }

    private float resolutionX, resolutionY;
    private float centerX, centerY;
    private float sizeX, sizeY;
    private float radiusLeftTop;
    private float radiusRightTop;
    private float radiusRightBottom;
    private float radiusLeftBottom;
    private float thickness;
    private float intensity;
    private float index;
    private int foregroundColor;

    private float fresnelIntensity;
    private float fresnelExponent;
    private int rimColor;
    private float specularIntensity;
    private float lightDirX, lightDirY, lightDirZ;
    private float dispersionIntensity;
    private float innerShadowIntensity;
    private float magnificationIntensity;
    private float magnificationRadius;
    private float curvature;
    private float edgeDistortion;

    public void update(
        float left, float top, float right, float bottom,
        float radiusLeftTop, float radiusRightTop, float radiusRightBottom, float radiusLeftBottom,
        float thickness,
        float intensity,
        float index,
        int foregroundColor
    ) {
        update(
            left, top, right, bottom,
            radiusLeftTop, radiusRightTop, radiusRightBottom, radiusLeftBottom,
            thickness,
            intensity,
            index,
            foregroundColor,
            PatataGlassConfig.getFresnelIntensity(),
            PatataGlassConfig.getFresnelExponent(),
            0x96FFFFFF,
            PatataGlassConfig.getSpecularIntensity(),
            -0.32f, -0.78f, 0.54f,
            PatataGlassConfig.getDispersionIntensity(),
            PatataGlassConfig.getInnerShadowIntensity()
        );
    }

    public void update(
        float left, float top, float right, float bottom,
        float radiusLeftTop, float radiusRightTop, float radiusRightBottom, float radiusLeftBottom,
        float thickness,
        float intensity,
        float index,
        int foregroundColor,
        float fresnelIntensity,
        float fresnelExponent,
        int rimColor,
        float specularIntensity,
        float lightDirX, float lightDirY, float lightDirZ,
        float dispersionIntensity,
        float innerShadowIntensity
    ) {
        update(
            left, top, right, bottom,
            radiusLeftTop, radiusRightTop, radiusRightBottom, radiusLeftBottom,
            thickness,
            intensity,
            index,
            foregroundColor,
            fresnelIntensity,
            fresnelExponent,
            rimColor,
            specularIntensity,
            lightDirX, lightDirY, lightDirZ,
            dispersionIntensity,
            innerShadowIntensity,
            PatataGlassConfig.getMagnificationIntensity(),
            PatataGlassConfig.getMagnificationRadius(),
            PatataGlassConfig.getCurvature(),
            PatataGlassConfig.getEdgeDistortion()
        );
    }

    public void update(
        float left, float top, float right, float bottom,
        float radiusLeftTop, float radiusRightTop, float radiusRightBottom, float radiusLeftBottom,
        float thickness,
        float intensity,
        float index,
        int foregroundColor,
        float fresnelIntensity,
        float fresnelExponent,
        int rimColor,
        float specularIntensity,
        float lightDirX, float lightDirY, float lightDirZ,
        float dispersionIntensity,
        float innerShadowIntensity,
        float magnificationIntensity,
        float magnificationRadius,
        float curvature,
        float edgeDistortion
    ) {
        float resolutionX = node.getWidth();
        float resolutionY = node.getHeight();
        float centerX = (left + right) / 2;
        float centerY = (top + bottom) / 2;
        float width = right - left, height = bottom - top;
        float sizeX = width / 2;
        float sizeY = height / 2;

        if (radiusLeftTop + radiusLeftBottom > height && (radiusLeftTop + radiusLeftBottom) > 0f) {
            float a = radiusLeftTop / (radiusLeftTop + radiusLeftBottom);
            radiusLeftTop = height * a;
            radiusLeftBottom = height * (1.0f - a);
        }
        if (radiusRightTop + radiusRightBottom > height && (radiusRightTop + radiusRightBottom) > 0f) {
            float a = radiusRightTop / (radiusRightTop + radiusRightBottom);
            radiusRightTop = height * a;
            radiusRightBottom = height * (1.0f - a);
        }

        final boolean geometryDirty = !initialized
            || changedGeo(this.resolutionX, resolutionX)
            || changedGeo(this.resolutionY, resolutionY)
            || changedGeo(this.centerX, centerX)
            || changedGeo(this.centerY, centerY)
            || changedGeo(this.sizeX, sizeX)
            || changedGeo(this.sizeY, sizeY)
            || changedGeo(this.radiusLeftTop, radiusLeftTop)
            || changedGeo(this.radiusRightTop, radiusRightTop)
            || changedGeo(this.radiusRightBottom, radiusRightBottom)
            || changedGeo(this.radiusLeftBottom, radiusLeftBottom);

        final boolean opticalDirty = !initialized
            || changedGeo(this.thickness, thickness)
            || Math.abs(this.intensity - intensity) > OPTICAL_EPSILON
            || Math.abs(this.index - index) > OPTICAL_EPSILON
            || this.foregroundColor != foregroundColor
            || Math.abs(this.fresnelIntensity - fresnelIntensity) > OPTICAL_EPSILON
            || Math.abs(this.fresnelExponent - fresnelExponent) > OPTICAL_EPSILON
            || this.rimColor != rimColor
            || Math.abs(this.specularIntensity - specularIntensity) > OPTICAL_EPSILON
            || Math.abs(this.lightDirX - lightDirX) > OPTICAL_EPSILON
            || Math.abs(this.lightDirY - lightDirY) > OPTICAL_EPSILON
            || Math.abs(this.lightDirZ - lightDirZ) > OPTICAL_EPSILON
            || Math.abs(this.dispersionIntensity - dispersionIntensity) > OPTICAL_EPSILON
            || Math.abs(this.innerShadowIntensity - innerShadowIntensity) > OPTICAL_EPSILON
            || Math.abs(this.magnificationIntensity - magnificationIntensity) > OPTICAL_EPSILON
            || Math.abs(this.magnificationRadius - magnificationRadius) > OPTICAL_EPSILON
            || Math.abs(this.curvature - curvature) > OPTICAL_EPSILON
            || Math.abs(this.edgeDistortion - edgeDistortion) > OPTICAL_EPSILON;

        if (geometryDirty) {
            shader.setFloatUniform("resolution", this.resolutionX = resolutionX, this.resolutionY = resolutionY);
            shader.setFloatUniform("center", this.centerX = centerX, this.centerY = centerY);
            shader.setFloatUniform("size", this.sizeX = sizeX, this.sizeY = sizeY);
            shader.setFloatUniform("radius", this.radiusRightBottom = radiusRightBottom, this.radiusRightTop = radiusRightTop, this.radiusLeftBottom = radiusLeftBottom, this.radiusLeftTop = radiusLeftTop);
        }

        if (opticalDirty) {
            this.foregroundColor = foregroundColor;
            this.rimColor = rimColor;

            final float a = Color.alpha(foregroundColor) / 255f;
            final float r = Color.red(foregroundColor) / 255f * a;
            final float g = Color.green(foregroundColor) / 255f * a;
            final float b = Color.blue(foregroundColor) / 255f * a;

            final float ra = Color.alpha(rimColor) / 255f;
            final float rr = Color.red(rimColor) / 255f * ra;
            final float rg = Color.green(rimColor) / 255f * ra;
            final float rb = Color.blue(rimColor) / 255f * ra;

            shader.setFloatUniform("thickness", this.thickness = thickness);
            shader.setFloatUniform("refract_intensity", this.intensity = intensity);
            shader.setFloatUniform("refract_index", this.index = index);
            shader.setFloatUniform("foreground_color_premultiplied", r, g, b, a);
            shader.setFloatUniform("fresnel_intensity", this.fresnelIntensity = fresnelIntensity);
            shader.setFloatUniform("fresnel_exponent", this.fresnelExponent = fresnelExponent);
            shader.setFloatUniform("rim_color_premultiplied", rr, rg, rb, ra);
            shader.setFloatUniform("specular_intensity", this.specularIntensity = specularIntensity);
            shader.setFloatUniform("light_dir", this.lightDirX = lightDirX, this.lightDirY = lightDirY, this.lightDirZ = lightDirZ);
            shader.setFloatUniform("dispersion_intensity", this.dispersionIntensity = dispersionIntensity);
            shader.setFloatUniform("inner_shadow_intensity", this.innerShadowIntensity = innerShadowIntensity);
            shader.setFloatUniform("magnification_intensity", this.magnificationIntensity = magnificationIntensity);
            shader.setFloatUniform("magnification_radius", this.magnificationRadius = magnificationRadius);
            shader.setFloatUniform("curvature", this.curvature = curvature);
            shader.setFloatUniform("edge_distortion", this.edgeDistortion = edgeDistortion);
        }

        if (geometryDirty || opticalDirty) {
            initialized = true;
            node.setRenderEffect(effect = RenderEffect.createRuntimeShaderEffect(shader, "img"));
            PatataGlassDiagnostics.recordRenderEffectUpdate(true);
        } else {
            PatataGlassDiagnostics.recordRenderEffectUpdate(false);
        }
    }

    private static boolean changedGeo(float prev, float next) {
        if ((prev == 0f) != (next == 0f)) {
            return true;
        }
        return Math.abs(prev - next) > GEOMETRY_EPSILON_PX;
    }
}
