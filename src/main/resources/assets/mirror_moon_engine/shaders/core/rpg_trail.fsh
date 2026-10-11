#version 150
uniform vec4 ColorModulator;
uniform float GameTime;
in vec4 vertexColor;
in vec2 surfaceUV;
out vec4 fragColor;

// Longitudinal UVs follow the actual swept path, including a curved ascent and landing.
void main() {
    float u=clamp(surfaceUV.x,0.0,1.0);
    float across=surfaceUV.y*2.0-1.0;
    float t=GameTime*1200.0;
    float edge=pow(max(0.0,1.0-across*across),2.4);
    float silk=exp(-pow(across*3.0,2.0));
    float bend=sin(u*8.0-t*3.1)*0.075+sin(u*19.0+t*1.9)*0.022;
    float strand=exp(-pow((across-bend)*18.0,2.0));
    float sideA=exp(-pow((across-.38-bend*.7)*24.0,2.0));
    float sideB=exp(-pow((across+.48-bend*.5)*28.0,2.0));
    float flow=.72+.28*pow(.5+.5*sin(u*31.0-t*14.0),4.0);
    float ends=smoothstep(0.0,.13,u)*(1.0-smoothstep(.975,1.0,u));
    vec4 base=vertexColor*ColorModulator;
    vec3 color=base.rgb*(.82+silk*.34)+vec3(.82,.97,1.0)*strand*.82;
    color+=base.rgb*(sideA*.48+sideB*.26)*flow;
    float alpha=base.a*edge*ends*(.42+silk*.36+strand*.45+sideA*.28+sideB*.16);
    if(alpha<.003)discard;
    fragColor=vec4(color,alpha);
}
