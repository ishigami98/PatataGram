package org.telegram.ui.Components.liquidglass;

import android.graphics.RuntimeShader;
import android.os.Build;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

/**
 * AGSL RuntimeShader definitions for real-time liquid glass refraction, dispersion, and rim lighting.
 */
public final class LiquidGlassShaders {

    private static final String TAG = "LiquidGlass";

    private LiquidGlassShaders() {}

    public static final String REFRACTION_SHADER =
        "\nuniform shader content;\n" +
        "\nuniform float2 size;\n" +
        "uniform float2 offset;\n" +
        "uniform float4 cornerRadii;\n" +
        "uniform float refractionHeight;\n" +
        "uniform float refractionAmount;\n" +
        "uniform float depthEffect;\n" +
        "\nfloat radiusAt(float2 coord, float4 radii) {\n" +
        "    if (coord.x >= 0.0) {\n" +
        "        if (coord.y <= 0.0) return radii.y;\n" +
        "        else return radii.z;\n" +
        "    } else {\n" +
        "        if (coord.y <= 0.0) return radii.x;\n" +
        "        else return radii.w;\n" +
        "    }\n" +
        "}\n" +
        "\nfloat sdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    float outside = length(max(cornerCoord, 0.0)) - radius;\n" +
        "    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);\n" +
        "    return outside + inside;\n" +
        "}\n" +
        "\nfloat2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {\n" +
        "        return sign(coord) * normalize(max(cornerCoord, 0.0));\n" +
        "    } else {\n" +
        "        float gradX = step(cornerCoord.y, cornerCoord.x);\n" +
        "        return sign(coord) * float2(gradX, 1.0 - gradX);\n" +
        "    }\n" +
        "}\n" +
        "\nfloat circleMap(float x) {\n" +
        "    return 1.0 - sqrt(1.0 - x * x);\n" +
        "}\n" +
        "\nhalf4 main(float2 coord) {\n" +
        "    float2 halfSize = size * 0.5;\n" +
        "    float2 centeredCoord = (coord + offset) - halfSize;\n" +
        "    float radius = radiusAt(coord, cornerRadii);\n" +
        "    \n" +
        "    float sd = sdRoundedRect(centeredCoord, halfSize, radius);\n" +
        "    if (-sd >= refractionHeight) {\n" +
        "        return content.eval(coord);\n" +
        "    }\n" +
        "    sd = min(sd, 0.0);\n" +
        "    \n" +
        "    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;\n" +
        "    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));\n" +
        "    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * (centeredCoord / max(length(centeredCoord), 0.0001)));\n" +
        "    \n" +
        "    float2 refractedCoord = coord + d * grad;\n" +
        "    return content.eval(refractedCoord);\n" +
        "}";

    public static final String REFRACTION_DISPERSION_SHADER =
        "\nuniform shader content;\n" +
        "\nuniform float2 size;\n" +
        "uniform float2 offset;\n" +
        "uniform float4 cornerRadii;\n" +
        "uniform float refractionHeight;\n" +
        "uniform float refractionAmount;\n" +
        "uniform float depthEffect;\n" +
        "uniform float chromaticAberration;\n" +
        "\nfloat radiusAt(float2 coord, float4 radii) {\n" +
        "    if (coord.x >= 0.0) {\n" +
        "        if (coord.y <= 0.0) return radii.y;\n" +
        "        else return radii.z;\n" +
        "    } else {\n" +
        "        if (coord.y <= 0.0) return radii.x;\n" +
        "        else return radii.w;\n" +
        "    }\n" +
        "}\n" +
        "\nfloat sdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    float outside = length(max(cornerCoord, 0.0)) - radius;\n" +
        "    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);\n" +
        "    return outside + inside;\n" +
        "}\n" +
        "\nfloat2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {\n" +
        "        return sign(coord) * normalize(max(cornerCoord, 0.0));\n" +
        "    } else {\n" +
        "        float gradX = step(cornerCoord.y, cornerCoord.x);\n" +
        "        return sign(coord) * float2(gradX, 1.0 - gradX);\n" +
        "    }\n" +
        "}\n" +
        "\nfloat circleMap(float x) {\n" +
        "    return 1.0 - sqrt(1.0 - x * x);\n" +
        "}\n" +
        "\nhalf4 main(float2 coord) {\n" +
        "    float2 halfSize = size * 0.5;\n" +
        "    float2 centeredCoord = (coord + offset) - halfSize;\n" +
        "    float radius = radiusAt(coord, cornerRadii);\n" +
        "    \n" +
        "    float sd = sdRoundedRect(centeredCoord, halfSize, radius);\n" +
        "    if (-sd >= refractionHeight) {\n" +
        "        return content.eval(coord);\n" +
        "    }\n" +
        "    sd = min(sd, 0.0);\n" +
        "    \n" +
        "    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;\n" +
        "    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));\n" +
        "    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * (centeredCoord / max(length(centeredCoord), 0.0001)));\n" +
        "    \n" +
        "    float2 refractedCoord = coord + d * grad;\n" +
        "    float dispersionIntensity = chromaticAberration * ((centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y));\n" +
        "    float2 dispersedCoord = d * grad * dispersionIntensity;\n" +
        "    \n" +
        "    half4 color = half4(0.0);\n" +
        "    \n" +
        "    half4 red = content.eval(refractedCoord + dispersedCoord);\n" +
        "    color.r += red.r / 3.5;\n" +
        "    color.a += red.a / 7.0;\n" +
        "    \n" +
        "    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));\n" +
        "    color.r += orange.r / 3.5;\n" +
        "    color.g += orange.g / 7.0;\n" +
        "    color.a += orange.a / 7.0;\n" +
        "    \n" +
        "    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));\n" +
        "    color.r += yellow.r / 3.5;\n" +
        "    color.g += yellow.g / 3.5;\n" +
        "    color.a += yellow.a / 7.0;\n" +
        "    \n" +
        "    half4 green = content.eval(refractedCoord);\n" +
        "    color.g += green.g / 3.5;\n" +
        "    color.a += green.a / 7.0;\n" +
        "    \n" +
        "    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));\n" +
        "    color.g += cyan.g / 3.5;\n" +
        "    color.b += cyan.b / 3.0;\n" +
        "    color.a += cyan.a / 7.0;\n" +
        "    \n" +
        "    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));\n" +
        "    color.b += blue.b / 3.0;\n" +
        "    color.a += blue.a / 7.0;\n" +
        "    \n" +
        "    half4 purple = content.eval(refractedCoord - dispersedCoord);\n" +
        "    color.r += purple.r / 7.0;\n" +
        "    color.b += purple.b / 3.0;\n" +
        "    color.a += purple.a / 7.0;\n" +
        "    \n" +
        "    return color;\n" +
        "}";

    public static final String RIM_HIGHLIGHT_SHADER =
        "\nuniform float2 size;\n" +
        "uniform float4 cornerRadii;\n" +
        "layout(color) uniform half4 color;\n" +
        "uniform float angle;\n" +
        "uniform float falloff;\n" +
        "\nfloat radiusAt(float2 coord, float4 radii) {\n" +
        "    if (coord.x >= 0.0) {\n" +
        "        if (coord.y <= 0.0) return radii.y;\n" +
        "        else return radii.z;\n" +
        "    } else {\n" +
        "        if (coord.y <= 0.0) return radii.x;\n" +
        "        else return radii.w;\n" +
        "    }\n" +
        "}\n" +
        "\nfloat sdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    float outside = length(max(cornerCoord, 0.0)) - radius;\n" +
        "    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);\n" +
        "    return outside + inside;\n" +
        "}\n" +
        "\nfloat2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {\n" +
        "    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));\n" +
        "    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {\n" +
        "        return sign(coord) * normalize(max(cornerCoord, 0.0));\n" +
        "    } else {\n" +
        "        float gradX = step(cornerCoord.y, cornerCoord.x);\n" +
        "        return sign(coord) * float2(gradX, 1.0 - gradX);\n" +
        "    }\n" +
        "}\n" +
        "\nhalf4 main(float2 coord) {\n" +
        "    float2 halfSize = size * 0.5;\n" +
        "    float2 centeredCoord = coord - halfSize;\n" +
        "    float radius = radiusAt(coord, cornerRadii);\n" +
        "    \n" +
        "    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));\n" +
        "    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);\n" +
        "    float2 normal = float2(cos(angle), sin(angle));\n" +
        "    float d = dot(grad, normal);\n" +
        "    float intensity = pow(abs(d), falloff);\n" +
        "    return color * intensity;\n" +
        "}";

    public static final String INTERACTIVE_HIGHLIGHT_SHADER =
        "\nuniform float2 size;\n" +
        "layout(color) uniform half4 color;\n" +
        "uniform float radius;\n" +
        "uniform float2 position;\n" +
        "\nhalf4 main(float2 coord) {\n" +
        "    float dist = distance(coord, position);\n" +
        "    float intensity = smoothstep(radius, radius * 0.5, dist);\n" +
        "    return color * intensity;\n" +
        "}";

    @Nullable
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    public static RuntimeShader compile(String source, String name) {
        try {
            return new RuntimeShader(source);
        } catch (Throwable t) {
            Log.e(TAG, "Failed to compile AGSL shader: " + name, t);
            return null;
        }
    }
}
