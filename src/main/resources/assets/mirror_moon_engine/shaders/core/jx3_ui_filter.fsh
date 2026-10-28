#version 150

uniform sampler2D Sampler0;
// ShaderInstance uploads JSON float arrays with glUniform1fv when count > 4.
// Keep the native packed x/y/weight/reserved layout in a scalar array so the
// declared GPU type agrees with that upload.
uniform float Taps[64];
uniform int TapCount;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 color = vec3(0.0);
    for (int tap = 0; tap < TapCount; ++tap) {
        int base = tap * 4;
        color += texture(Sampler0, texCoord + vec2(Taps[base], Taps[base + 1])).rgb * Taps[base + 2];
    }
    fragColor = vec4(color, 1.0);
}
