#version 330

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 localPos;
in vec2 screenUv;
flat in vec2 halfSize;
flat in vec4 radii;
flat in float glassFade;

out vec4 fragColor;

float cornerRadius(vec2 p) {
    return p.x < 0.0 ? (p.y < 0.0 ? radii.x : radii.w) : (p.y < 0.0 ? radii.y : radii.z);
}

void main() {
    float radius = cornerRadius(localPos);
    vec2 q = abs(localPos) - halfSize + radius;
    float distance = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    float coverage = clamp(0.5 - distance / max(fwidth(distance), 1e-4), 0.0, 1.0);
    vec3 background = texture(Sampler0, screenUv).rgb;
    float noise = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    vec3 color = mix(background, vertexColor.rgb, vertexColor.a) + (noise - 0.5) / 255.0;
    fragColor = vec4(color, coverage * glassFade);
}
