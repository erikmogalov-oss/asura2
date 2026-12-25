#version 330

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in vec4 radii;

out vec4 fragColor;

vec3 hsv(float h, float s, float v) {
    vec3 k = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return v * mix(vec3(1.0), k, s);
}

void main() {
    float radius = halfSize.x;
    float len = length(localPos);
    float distance = len - radius;
    float coverage = clamp(0.5 - distance / max(fwidth(distance), 1e-4), 0.0, 1.0);
    float hue = fract(atan(localPos.y, localPos.x) / 6.28318530718);
    float sat = clamp(len / radius, 0.0, 1.0);
    fragColor = vec4(hsv(hue, sat, vertexColor.r), vertexColor.a * coverage);
}
