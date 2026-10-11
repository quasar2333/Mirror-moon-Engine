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
float radius=length(p);float rings=ridge(sin(radius*24.0+n*2.0-t*1.3),18.0);float streak=ridge(sin(p.x*18.0-p.y*9.0+n*7.0+t*1.8),11.0);float stars=pow(noise(p*29.0+vec2(t*.05,0)),22.0);vec3 c=base.rgb*(.66+n*.38)+vec3(.81,.49,1.0)*(rings*.62+streak*.47)+vec3(.88,.83,1.0)*stars*2.0;fragColor=vec4(c,base.a*(.70+streak*.24));}
