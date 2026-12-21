package com.anatero.cmp.motion

internal const val BEAM_SHADER = """
uniform float2 size;
uniform float density;
uniform float cornerRadius;
uniform float phase;
uniform float direction;
uniform float mode;
uniform float side;
uniform float arc;
uniform float glow;
uniform float intensity;
uniform float count;
uniform float4 colors[8];
const float PI = 3.14159265;
float sdRoundedBox(float2 p, float2 hs, float r) {
    float2 q = abs(p) - (hs - r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}
float perimeterParam(float2 p, float2 hs, float r) {
    float2 ih = max(hs - r, float2(0.0));
    float q = PI * r * 0.5;
    float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
    float baseBL = ih.y + q + 2.0 * ih.x;
    float baseL = baseBL + q;
    float baseTL = baseL + 2.0 * ih.y;
    float baseTR = baseTL + q + 2.0 * ih.x;
    float2 ap = abs(p);
    float s = 0.0;
    if (ap.x > ih.x && ap.y > ih.y) {
        float2 v = ap - ih;
        float ang = atan(v.y, v.x);
        if (p.x >= 0.0 && p.y >= 0.0) {
            s = ih.y + r * ang;
        } else if (p.x < 0.0 && p.y >= 0.0) {
            s = baseBL + r * (PI * 0.5 - ang);
        } else if (p.x < 0.0) {
            s = baseTL + r * ang;
        } else {
            s = baseTR + r * (PI * 0.5 - ang);
        }
    } else if ((hs.x - ap.x) < (hs.y - ap.y)) {
        if (p.x >= 0.0) {
            s = p.y >= 0.0 ? p.y : L + p.y;
        } else {
            s = baseL + (ih.y - p.y);
        }
    } else {
        if (p.y >= 0.0) {
            s = ih.y + q + (ih.x - p.x);
        } else {
            s = baseTL + q + (p.x + ih.x);
        }
    }
    return fract(s / max(L, 0.001));
}
float4 samplePalette(float t) {
    int n = int(count);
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
float2 boundaryPoint(float s, float2 hs, float r) {
    float2 ih = max(hs - r, float2(0.0));
    float q = PI * r * 0.5;
    float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
    s = s - L * floor(s / max(L, 0.001));
    float l = ih.y;
    if (s < l) { return float2(hs.x, s); }
    s -= l;
    l = q;
    if (s < l) { float a = s / r; return float2(ih.x, ih.y) + r * float2(cos(a), sin(a)); }
    s -= l;
    l = 2.0 * ih.x;
    if (s < l) { return float2(ih.x - s, hs.y); }
    s -= l;
    l = q;
    if (s < l) { float a = PI * 0.5 + s / r; return float2(-ih.x, ih.y) + r * float2(cos(a), sin(a)); }
    s -= l;
    l = 2.0 * ih.y;
    if (s < l) { return float2(-hs.x, ih.y - s); }
    s -= l;
    l = q;
    if (s < l) { float a = PI + s / r; return float2(-ih.x, -ih.y) + r * float2(cos(a), sin(a)); }
    s -= l;
    l = 2.0 * ih.x;
    if (s < l) { return float2(-ih.x + s, -hs.y); }
    s -= l;
    l = q;
    if (s < l) { float a = PI * 1.5 + s / r; return float2(ih.x, -ih.y) + r * float2(cos(a), sin(a)); }
    s -= l;
    return float2(hs.x, -ih.y + s);
}
float4 orbitGlowBlobs(float2 p, float dist, float2 hs, float r, float sigmaBase) {
    float2 ih = max(hs - r, float2(0.0));
    float q = PI * r * 0.5;
    float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
    float delta = arc * L / 24.0;
    float sigma = max(sigmaBase, 0.8 * delta);
    if (dist > 3.0 * sigma) { return float4(0.0); }
    float inv2s2 = 0.5 / (sigma * sigma);
    float norm = delta / (sigma * 2.50663);
    float start = 1.0 - arc;
    float4 acc = float4(0.0);
    for (int k = 0; k < 24; k++) {
        float t = (float(k) + 0.5) / 24.0;
        float sp = fract(start + t * arc + direction * phase);
        float2 pt = boundaryPoint(sp * L, hs, r);
        float2 dv = p - pt;
        float g = exp(-dot(dv, dv) * inv2s2);
        if (g < 0.003) { continue; }
        float bell = pow(max(sin(PI * t), 0.0), 1.6);
        float4 c4 = samplePalette(t);
        float v = g * norm * bell * clamp(c4.a, 0.0, 1.0);
        acc += float4(c4.rgb * v, v);
    }
    return acc;
}
half4 main(float2 fragCoord) {
    float2 position = fragCoord / density;
    float2 hs = size * 0.5;
    float r = min(cornerRadius, min(hs.x, hs.y));
    float2 p = position - hs;
    float dist = -sdRoundedBox(p, hs, r);
    if (dist < 0.0) { return half4(0.0); }
    float4 acc = float4(0.0);
    if (mode < 0.5) {
        float a = perimeterParam(p, hs, r);
        float tt = (fract(a - direction * phase) - (1.0 - arc)) / arc;
        if (tt >= 0.0) {
            float profile = pow(max(sin(PI * clamp(tt, 0.0, 1.0)), 0.0), 1.2);
            float crisp = 1.0 - smoothstep(0.5, 2.25, dist);
            float halo = 0.6 * exp(-dist / max(glow * 0.1, 0.6));
            float4 c4 = samplePalette(tt);
            float w = (crisp + halo) * profile * clamp(c4.a, 0.0, 1.0);
            acc += float4(c4.rgb * w, w);
        }
        acc += 0.55 * orbitGlowBlobs(p, dist, hs, r, max(glow, 0.001) * 0.7);
    } else {
        float u;
        float edgeDist;
        int s = int(side + 0.5);
        if (s == 1) {
            u = position.x / size.x;
            edgeDist = position.y;
        } else if (s == 2) {
            u = position.x / size.x;
            edgeDist = size.y - position.y;
        } else if (s == 3) {
            u = position.y / size.y;
            edgeDist = position.x;
        } else {
            u = position.y / size.y;
            edgeDist = size.x - position.x;
        }
        float len = 0.28;
        float tri = phase < 0.5 ? phase * 2.0 : (1.0 - phase) * 2.0;
        float eased = tri * tri * (3.0 - 2.0 * tri);
        float c = len * 0.5 + (1.0 - len) * eased;
        float k = (u - (c - len * 0.5)) / len;
        if (k < 0.0 || k > 1.0) { return half4(0.0); }
        float tp = 1.0 - abs(2.0 * k - 1.0);
        float profile = tp * tp * (3.0 - 2.0 * tp);
        float4 c4 = samplePalette(k);
        float crisp = 1.0 - smoothstep(0.5, 2.25, edgeDist);
        float halo = 0.8 * exp(-edgeDist / max(glow * 0.2, 0.5));
        float wide = 0.6 * exp(-pow(edgeDist / max(glow, 0.001), 1.4));
        float w = ((crisp + halo) * profile + wide * profile) * clamp(c4.a, 0.0, 1.0);
        acc += float4(c4.rgb * w, w);
    }
    float total = acc.a;
    if (total <= 0.0001) { return half4(0.0); }
    float3 rgb = acc.rgb / total;
    float a = clamp(total * intensity, 0.0, 1.0);
    return half4(half3(rgb) * half(a), half(a));
}
"""
