#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

const float PADDING = 12.0;
const float RADIUS_SCALE = 16.0;

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;

out vec4 vertexColor;
out vec2 localPos;
flat out vec2 halfSize;
flat out vec4 radii;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color * ColorModulator;
    localPos = UV0;
    halfSize = abs(UV0) - PADDING;
    radii = min(vec4(UV1, UV2) / RADIUS_SCALE, vec4(min(halfSize.x, halfSize.y)));
}
