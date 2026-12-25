#version 330

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform AsuraPost {
    vec4 Params4;
    vec4 Params2_4;
    vec4 SkyRot4;
    vec4 ViewScale4;
    vec4 CloudDrift4;
    vec4 SkyZenith4;
    vec4 SkyHorizon4;
    vec4 SkyNadir4;
    vec4 SunDir4;
    vec4 SunColor4;
    vec4 CloudLit4;
    vec4 CloudShadow4;
    vec4 HazeColor4;
    vec4 GlowDir4;
};

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

vec3 getSkyDirection(vec3 v) {
    vec3 p = vec3(v.x, v.y * SkyRot4.x + v.z * SkyRot4.y, v.z * SkyRot4.x - v.y * SkyRot4.y);
    p = normalize(p);
    return vec3(p.x * SkyRot4.z + p.z * SkyRot4.w, p.y, p.z * SkyRot4.z - p.x * SkyRot4.w);
}

float hash21(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float hash13(vec3 p) {
    vec3 q = fract(p * 0.1031);
    q += dot(q, q.zyx + 31.32);
    return fract((q.x + q.y) * q.z);
}

float valueNoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = p - i;
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float valueNoise3(vec3 p) {
    vec3 ip = floor(p);
    vec3 fp = p - ip;
    vec3 sp = fp * fp * (3.0 - 2.0 * fp);
    float n000 = hash13(ip);
    float n100 = hash13(ip + vec3(1.0, 0.0, 0.0));
    float n010 = hash13(ip + vec3(0.0, 1.0, 0.0));
    float n110 = hash13(ip + vec3(1.0, 1.0, 0.0));
    float n001 = hash13(ip + vec3(0.0, 0.0, 1.0));
    float n101 = hash13(ip + vec3(1.0, 0.0, 1.0));
    float n011 = hash13(ip + vec3(0.0, 1.0, 1.0));
    float n111 = hash13(ip + vec3(1.0, 1.0, 1.0));
    return mix(
            mix(mix(n000, n100, sp.x), mix(n010, n110, sp.x), sp.y),
            mix(mix(n001, n101, sp.x), mix(n011, n111, sp.x), sp.y),
            sp.z
    );
}

float cloudDensity(vec3 p, float hf, float detail, float coverBias, float floorSoft) {
    float d = (0.667 * valueNoise3(p) + 0.333 * valueNoise3(p * 2.07)) - coverBias;
    d -= 0.34 * smoothstep(0.50, 1.0, hf);
    d *= smoothstep(0.0, floorSoft, hf);
    if (d <= 0.0) {
        return 0.0;
    }
    if (detail > 0.12) {
        d -= 0.11 * detail * valueNoise3(p * 3.9 + vec3(0.0, CloudDrift4.z, 0.0));
    }
    return max(d, 0.0);
}

vec4 cloudLayer(vec3 dir, float sunAlign) {
    float cover = Params4.z;
    if (cover <= 0.001 || dir.y < 0.021) {
        return vec4(0.0);
    }

    float cloudDark = Params4.w;
    int steps = 5;
    if (dir.y < 0.40) {
        steps = 4;
    }
    if (dir.y < 0.15) {
        steps = 3;
    }
    float invSteps = 1.0 / float(steps);
    float densityGain = 7.0 * invSteps;

    float dy = max(dir.y, 0.055);
    vec2 drift = CloudDrift4.xy;
    float scale = Params2_4.x * 0.80;
    float jitter = fract(dot(gl_FragCoord.xy, vec2(0.7548776662, 0.5698402909)));

    vec3 shadow = CloudShadow4.xyz * (1.0 - 0.55 * cloudDark);
    vec3 body = vec3(0.0);
    float alpha = 0.0;
    float opticalAbove = 0.0;

    float c = clamp(cover, 0.0, 1.0);
    float coverBias = mix(0.66, 0.27, c);
    float floorSoft = mix(0.035, 0.20, c);
    float litShare = 1.0 - 0.45 * cloudDark;
    float s2 = sunAlign * sunAlign;
    float s3 = s2 * sunAlign;
    float s6 = s3 * s3;
    vec3 silver = SunColor4.xyz * s6;
    vec3 sunTint = SunColor4.xyz * (0.06 * s3 * (1.0 - cloudDark));
    float absorb = mix(9.5, 5.2, c);
    float silverK = 0.34 * (1.0 - cloudDark);

    for (int i = steps - 1; i >= 0; i--) {
        float hf = (float(i) + jitter) * invSteps;
        float t = mix(1.0, 2.15, hf) / dy;
        float detail = 1.0 - smoothstep(7.0, 26.0, t);
        vec2 hp = (dir.xz * t) * scale + drift;
        vec3 p = vec3(hp.x, hf * 1.7, hp.y);

        float density = cloudDensity(p, hf, detail, coverBias, floorSoft) * densityGain;
        if (density <= 0.0) {
            continue;
        }

        float lightAbove = exp(-opticalAbove * 2.2);
        opticalAbove += density;

        vec3 lit = CloudLit4.xyz * (0.90 + 0.20 * hf);
        vec3 slice = mix(shadow, lit, lightAbove * litShare);
        slice *= 0.52 + 0.48 * smoothstep(0.0, 0.60, hf);
        slice += silver * (lightAbove * silverK);
        slice += sunTint;

        float a = 1.0 - exp(-density * absorb);
        body = slice * a + body * (1.0 - a);
        alpha = a + alpha * (1.0 - a);
    }

    if (alpha <= 0.001) {
        return vec4(0.0);
    }

    float distant = 1.0 - smoothstep(0.06, 0.62, dir.y);
    body = mix(body, SkyHorizon4.xyz, distant * 0.58);
    alpha *= smoothstep(0.020, 0.185, dir.y);
    return vec4(body, alpha);
}

vec3 weatherSky(vec3 dir) {
    float sunAlign = max(dot(dir, SunDir4.xyz), 0.0);

    float up = clamp(dir.y, 0.0, 1.0);
    vec3 color = mix(SkyHorizon4.xyz, SkyZenith4.xyz, pow(up, 0.58));
    color = mix(color, SkyNadir4.xyz, smoothstep(0.0, 0.62, -dir.y));

    float s2 = sunAlign * sunAlign;
    float s4 = s2 * s2;
    float s8 = s4 * s4;
    float s16 = s8 * s8;
    float s32 = s16 * s16;
    float s64 = s32 * s32;
    float s128 = s64 * s64;
    float glare = s4 * s2 * sunAlign * 0.16 + s128 * s8 * s4 * 0.5;
    float horizonFade = 0.30 + 0.70 * smoothstep(-0.20, 0.10, dir.y);
    color += SunColor4.xyz * (glare * Params4.y * horizonFade);

    vec4 clouds = cloudLayer(dir, sunAlign);
    color = mix(color, clouds.rgb, clouds.a);

    float hazeAmount = Params2_4.y;
    if (hazeAmount > 0.001) {
        float band = exp(-abs(dir.y) * (3.4 - 1.6 * hazeAmount));
        float drift = 0.86 + 0.14 * valueNoise2(vec2(atan(dir.z, dir.x) * 1.8, dir.y * 3.0) + vec2(CloudDrift4.w, 0.0));
        float g = max(dot(dir, GlowDir4.xyz), 0.0);
        float g2 = g * g;
        float sun = 0.75 + 0.55 * g2 * g2 * Params2_4.z;
        color += HazeColor4.xyz * (hazeAmount * band * drift * sun);
    }

    color = vec3(1.0) - exp(-color * 1.9);
    color += (hash21(gl_FragCoord.xy) - 0.5) * 0.0045;
    return clamp(color, 0.0, 1.0);
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 viewDirection = normalize(vec3(ndc.x * ViewScale4.x, ndc.y * ViewScale4.y, -1.0));
    vec3 skyDirection = getSkyDirection(viewDirection);
    vec3 shaderColor = weatherSky(skyDirection);

    float amount = clamp(Params4.x, 0.0, 1.0);
    float lowerSky = 1.0 - smoothstep(-0.18, 0.18, skyDirection.y);
    float blend = clamp(mix(amount, max(amount, 0.96), lowerSky * smoothstep(0.02, 0.18, amount)), 0.0, 1.0);

    if (blend > 0.999) {
        fragColor = vec4(shaderColor, 1.0);
    } else {
        vec4 source = texture(InSampler, texCoord);
        fragColor = vec4(mix(source.rgb, shaderColor, blend), source.a);
    }
}
