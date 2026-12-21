package com.anatero.cmp.motion

internal const val BEAM_PATH_SHADER = """
uniform float density;
uniform float count;
uniform float2 points[64];
uniform float spacing;
uniform float glow;
uniform float intensity;
uniform float pcount;
uniform float4 colors[8];
const float PI = 3.14159265;
float4 samplePalette(float t) {
    int n = int(pcount);
    float4 result = colors[0];
    if (n <= 1) {
        return result;
    }
    float x = clamp(t, 0.0, 1.0) * float(n - 1);
    for (int i = 0; i < 7; i++) {
        if (i + 1 < n) {
            result = mix(result, colors[i + 1], clamp(x - float(i), 0.0, 1.0));
        }
    }
    return result;
}
half4 main(float2 fragCoord) {
    float2 p = fragCoord / density;
    int n = int(count);
    float best = 100000.0;
    float bestT = 0.0;
    for (int i = 0; i < 63; i++) {
        if (i + 1 < n) {
            float2 a = points[i];
            float2 ab = points[i + 1] - a;
            float h = clamp(dot(p - a, ab) / max(dot(ab, ab), 0.0001), 0.0, 1.0);
            float d = length(p - a - ab * h);
            if (d < best) {
                best = d;
                bestT = (float(i) + h) / float(n - 1);
            }
        }
    }
    float4 acc = float4(0.0);
    float profile = pow(max(sin(PI * bestT), 0.0), 1.2);
    float crisp = 1.0 - smoothstep(0.5, 2.25, best);
    float halo = 0.6 * exp(-best / max(glow * 0.1, 0.6));
    float4 c4 = samplePalette(bestT);
    float w = (crisp + halo) * profile * clamp(c4.a, 0.0, 1.0);
    acc += float4(c4.rgb * w, w);
    float sigma = max(glow * 0.7, 0.8 * spacing);
    if (best < 3.0 * sigma) {
        float inv2s2 = 0.5 / (sigma * sigma);
        float norm = spacing / (sigma * 2.50663);
        float4 blobs = float4(0.0);
        for (int k = 0; k < 64; k++) {
            if (k < n) {
                float t = float(k) / float(n - 1);
                float2 dv = p - points[k];
                float g = exp(-dot(dv, dv) * inv2s2);
                if (g > 0.003) {
                    float bell = pow(max(sin(PI * t), 0.0), 1.6);
                    float4 c = samplePalette(t);
                    float v = g * norm * bell * clamp(c.a, 0.0, 1.0);
                    blobs += float4(c.rgb * v, v);
                }
            }
        }
        acc += 0.55 * blobs;
    }
    float total = acc.a;
    if (total <= 0.0001) { return half4(0.0); }
    float3 rgb = acc.rgb / total;
    float a = clamp(total * intensity, 0.0, 1.0);
    return half4(half3(rgb) * half(a), half(a));
}
"""
