#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 t = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 c = texture(InSampler, texCoord + t * vec2(-1.0, -1.0)).rgb
        + texture(InSampler, texCoord + t * vec2(1.0, -1.0)).rgb
        + texture(InSampler, texCoord + t * vec2(-1.0, 1.0)).rgb
        + texture(InSampler, texCoord + t * vec2(1.0, 1.0)).rgb;
    fragColor = vec4(c * 0.25, 1.0);
}
