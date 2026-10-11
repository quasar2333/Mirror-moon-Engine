#version 150
uniform vec4 ColorModulator;
uniform float GameTime;
in vec4 vertexColor;
in vec2 surfaceUV;
out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float sum=0.0,amp=0.5;for(int i=0;i<4;i++){sum+=amp*noise(p);p=mat2(1.6,-1.2,1.2,1.6)*p+3.7;amp*=0.5;}return sum;}
float ridge(float v,float width){return exp(-abs(v)*width);}
vec3 hue(float h){return clamp(abs(fract(h+vec3(0,0.6667,0.3333))*6.0-3.0)-1.0,0.0,1.0);}
void main(){vec2 p=surfaceUV;float t=GameTime*1200.0;vec4 base=vertexColor*ColorModulator;float n=fbm(p*2.8+vec2(t*.15,-t*.23));
float filament=ridge(sin(p.x*12.0+p.y*6.0+n*5.0-t*2.0),11.0);float veins=ridge(sin(p.y*26.0+n*8.0+t),19.0);float core=pow(base.a,1.4);vec3 c=base.rgb*(.64+n*.48)+vec3(.48,.92,.80)*(filament*.70+veins*.28)+vec3(.74,1.0,.91)*core*.18;fragColor=vec4(c,base.a*(.72+filament*.22));}
