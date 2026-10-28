#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform vec4 MaskBounds;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 maskUV = vec2(gl_FragCoord.x - MaskBounds.x, MaskBounds.y - gl_FragCoord.y) / MaskBounds.zw;
    if (any(lessThan(maskUV, vec2(0.0))) || any(greaterThan(maskUV, vec2(1.0)))) discard;
    vec4 color = texture(Sampler0, texCoord) * vertexColor * ColorModulator;
    color.a *= texture(Sampler1, maskUV).a;
    if (color.a < 0.0039) discard;
    fragColor = color;
}
