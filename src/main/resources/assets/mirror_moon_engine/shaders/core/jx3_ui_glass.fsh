#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform vec2 ScreenSize;
in vec2 maskCoord;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    float alpha = texture(Sampler0, maskCoord).a * vertexColor.a * ColorModulator.a;
    if (alpha < 0.0039215686) discard;
    fragColor = vec4(texture(Sampler1, gl_FragCoord.xy / ScreenSize).rgb, alpha);
}
