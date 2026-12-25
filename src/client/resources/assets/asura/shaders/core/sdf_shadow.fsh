#version 330

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in vec4 radii;

out vec4 fragColor;

const float PADDING = 12.0;

void main() {
    float radius = localPos.x < 0.0 ? (localPos.y < 0.0 ? radii.x : radii.w) : (localPos.y < 0.0 ? radii.y : radii.z);
    vec2 q = abs(localPos) - halfSize + radius;
    float distance = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    float a = 1.0 - clamp(distance / PADDING, 0.0, 1.0);
    fragColor = vec4(vertexColor.rgb, vertexColor.a * a * a * a);
}
