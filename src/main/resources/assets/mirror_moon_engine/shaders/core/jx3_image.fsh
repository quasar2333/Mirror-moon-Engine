#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float QuadData[128];
in vec4 vertexColor;
in vec2 texCoord0;
flat in int quadIndex;
out vec4 fragColor;

void main() {
    int at = quadIndex * 8;
    vec2 extent = vec2(QuadData[at + 2], QuadData[at + 3]);
    vec2 uv = texCoord0;
    if (extent.x != 0.0 && extent.y != 0.0) {
        // Derive atlas coordinates from local physical pixels, independently of screen position.
        vec2 origin = vec2(QuadData[at], QuadData[at + 1]);
        vec2 source = vec2(QuadData[at + 4], QuadData[at + 5]);
        vec2 size = vec2(QuadData[at + 6], QuadData[at + 7]);
        uv = (source + (gl_FragCoord.xy - origin) / extent * size) / vec2(textureSize(Sampler0, 0));
    }
    // Retain the existing texture sampler, alpha cutoff, blending and color modulation.
    vec4 color = texture(Sampler0, uv) * vertexColor;
    if (color.a < 0.1) discard;
    fragColor = color * ColorModulator;
}
