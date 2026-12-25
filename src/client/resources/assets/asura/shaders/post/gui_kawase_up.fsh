#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 t = 1.0 / vec2(textureSize(InSampler, 0));
    vec2 h = t * 0.5;
    vec3 c = texture(InSampler, texCoord + vec2(-t.x, 0.0)).rgb;
    c += texture(InSampler, texCoord + vec2(t.x, 0.0)).rgb;
    c += texture(InSampler, texCoord + vec2(0.0, -t.y)).rgb;
    c += texture(InSampler, texCoord + vec2(0.0, t.y)).rgb;
    c += texture(InSampler, texCoord + vec2(-h.x, h.y)).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(h.x, h.y)).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(-h.x, -h.y)).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(h.x, -h.y)).rgb * 2.0;
    fragColor = vec4(c / 12.0, 1.0);
}
