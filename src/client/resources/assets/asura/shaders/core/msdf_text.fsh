#version 330

uniform sampler2D Sampler0;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

const float PX_RANGE = 6.0;

void main() {
    vec3 msd = texture(Sampler0, texCoord).rgb;
    float sd = max(min(msd.r, msd.g), min(max(msd.r, msd.g), msd.b)) - 0.5;
    vec2 unit = vec2(PX_RANGE) / vec2(textureSize(Sampler0, 0));
    float range = max(0.5 * dot(unit, 1.0 / fwidth(texCoord)), 1.0);
    fragColor = vec4(vertexColor.rgb, vertexColor.a * clamp(sd * range + 0.5, 0.0, 1.0));
}
