#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform vec4 BaseColor;
uniform vec4 ColorBounds;
uniform vec4 MaskBounds;
uniform vec2 ColorOffset;
uniform vec2 ColorScale;
uniform vec2 ColorSpeed;
uniform vec2 MaskOffset;
uniform vec2 MaskScale;
uniform vec2 MaskSpeed;
uniform float ColorRotation;
uniform float MaskRotation;
uniform float ColorRepeat;
uniform float MaskRepeat;
uniform float MaskEnabled;
uniform float MotionTime;
uniform float Brightness;
uniform float Opacity;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
vec2 transformUV(vec2 uv, vec2 scale, vec2 offset, vec2 speed, float rotation) {
    uv = (uv - 0.5) * scale;
    float c = cos(radians(rotation)), s = sin(radians(rotation));
    return vec2(c * uv.x - s * uv.y, s * uv.x + c * uv.y) + 0.5 + offset + speed * MotionTime;
}
vec4 sourceSample(sampler2D source, vec2 uv, vec4 bounds, float repeatUV) {
    if (repeatUV >= 0.5) uv = fract(uv);
    else if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) return vec4(0.0);
    return texture(source, bounds.xy + uv * bounds.zw);
}
void main() {
    vec2 colorUV = transformUV(texCoord, ColorScale, ColorOffset, ColorSpeed, ColorRotation);
    vec4 sourceColor = sourceSample(Sampler0, colorUV, ColorBounds, ColorRepeat);
    vec4 color = sourceColor * vertexColor * BaseColor * ColorModulator;
    if (MaskEnabled > 0.5) {
        vec2 maskUV = transformUV(texCoord, MaskScale, MaskOffset, MaskSpeed, MaskRotation);
        color.a *= sourceSample(Sampler1, maskUV, MaskBounds, MaskRepeat).a;
    }
    // The native FX source is unavailable. Calibrate emission against the real
    // JX3 capture using the gold/white pixels already in the original texture;
    // keep its brown interior, shape and alpha rather than drawing a new arc.
    float goldEdge = smoothstep(0.55, 0.78, dot(sourceColor.rgb, vec3(0.2126, 0.7152, 0.0722)));
    color.a *= Opacity;
    if (color.a < 0.0039) discard;
    fragColor = vec4(color.rgb * color.a * Brightness * (1.0 + 0.8 * goldEdge), color.a);
}
