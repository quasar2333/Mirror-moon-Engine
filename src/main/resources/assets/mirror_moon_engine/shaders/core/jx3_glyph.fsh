#version 150
#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
in vec2 glyphCoord;
flat in ivec2 glyphExtent;
flat in ivec2 atlasOrigin;
out vec4 fragColor;

float coverage(ivec2 pixel) {
    if (any(lessThan(pixel, ivec2(0))) || any(greaterThanEqual(pixel, glyphExtent))) return 0.0;
    return texelFetch(Sampler0, atlasOrigin + pixel, 0).r;
}

void main() {
    // Interpolate in glyph-local texels. Atlas relocation cannot change varying precision,
    // and samples outside this glyph are transparent rather than neighboring letters.
    vec2 at = glyphCoord - 0.5;
    ivec2 pixel = ivec2(floor(at));
    vec2 amount = fract(at);
    float alpha = mix(mix(coverage(pixel), coverage(pixel + ivec2(1, 0)), amount.x),
                      mix(coverage(pixel + ivec2(0, 1)), coverage(pixel + ivec2(1, 1)), amount.x), amount.y);
    // FreeType grayscale is coverage, not a second multiplication of text RGB.
    vec4 color = vec4(1.0, 1.0, 1.0, alpha) * vertexColor * ColorModulator;
    if (color.a < 0.1) discard;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
