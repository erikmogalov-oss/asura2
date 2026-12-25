#version 330

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in vec4 radii;

out vec4 fragColor;

float cornerRadius(vec2 p) {
    return p.x < 0.0 ? (p.y < 0.0 ? radii.x : radii.w) : (p.y < 0.0 ? radii.y : radii.z);
}

void main() {
    float radius = cornerRadius(localPos);
    vec2 q = abs(localPos) - halfSize + radius;
    float distance = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    float coverage = clamp(0.5 - distance / max(fwidth(distance), 1e-4), 0.0, 1.0);

    vec2 norm = clamp((localPos + halfSize) / (2.0 * halfSize), 0.0, 1.0);
    vec2 texSize = vec2(textureSize(Sampler0, 0));
    vec2 faceUv = (vec2(8.0, 8.0) + norm * 8.0) / texSize;
    vec4 face = texture(Sampler0, faceUv);
    if (texSize.y >= 63.5) {
        vec2 hatUv = (vec2(40.0, 8.0) + norm * 8.0) / texSize;
        vec4 hat = texture(Sampler0, hatUv);
        face.rgb = mix(face.rgb, hat.rgb, hat.a);
    }

    fragColor = vec4(face.rgb * vertexColor.rgb, coverage * vertexColor.a);
}
