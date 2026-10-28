#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform vec4 ColorBounds;
uniform vec4 MaskBounds;
uniform float MaskRotation;
uniform float Brightness;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 uv = (texCoord - ColorBounds.xy) / ColorBounds.zw - 0.5;
    float angle = radians(MaskRotation);
    float c = cos(angle), s = sin(angle);
    vec2 maskUV = vec2(c * uv.x - s * uv.y, s * uv.x + c * uv.y) + 0.5;
    vec4 color = texture(Sampler0, texCoord) * vertexColor * ColorModulator;
    color.a *= texture(Sampler1, MaskBounds.xy + maskUV * MaskBounds.zw).a;
    if (color.a < 0.0039) discard;
    // InvsrcAlpha destination blending; premultiply each masked source layer.
    fragColor = vec4(color.rgb * color.a * Brightness, color.a);
}
