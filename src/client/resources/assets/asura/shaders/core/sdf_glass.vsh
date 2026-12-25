#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

const float PADDING = 1.0;
const float RADIUS_SCALE = 16.0;
const float FADE_SCALE = 10000.0;

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;

out vec4 vertexColor;
out vec2 localPos;
out vec2 screenUv;
flat out vec2 halfSize;
flat out vec4 radii;
flat out float glassFade;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    screenUv = gl_Position.xy / gl_Position.w * 0.5 + 0.5;
#ifdef FLIP_Y
    screenUv.y = 1.0 - screenUv.y;
#endif
    vertexColor = Color * ColorModulator;
    localPos = UV0;
    halfSize = abs(UV0) - PADDING;
    radii = min(vec4(UV1.x, UV1.y, UV2.x, UV1.x) / RADIUS_SCALE, vec4(min(halfSize.x, halfSize.y)));
    glassFade = clamp(float(UV2.y) / FADE_SCALE, 0.0, 1.0);
}
