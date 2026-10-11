#version 150
uniform vec4 ColorModulator;
in vec4 vertexColor;
in vec2 surfaceUV;
out vec4 fragColor;
void main(){vec4 c=vertexColor*ColorModulator;fragColor=vec4(c.rgb,c.a);}
