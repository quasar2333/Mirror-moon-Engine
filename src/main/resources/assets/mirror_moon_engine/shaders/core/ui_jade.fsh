#version 150
in vec4 vertexColor;
in vec2 surfacePosition;
uniform vec4 ColorModulator;
uniform float GameTime;
out vec4 fragColor;
void main(){
    vec2 p=surfacePosition*0.017;
    float t=GameTime*1200.0;
    float folds=sin(p.y*1.9+sin(p.x*1.4)+sin(p.y*.7+p.x*1.1)*.8);
    float vein=pow(1.0-abs(sin(p.x*.9+p.y*1.3+folds)),14.0);
    float fleck=pow(max(0.0,sin(p.x*2.1-p.y*.7+folds*.5-t*.035)),8.0);
    vec3 c=vertexColor.rgb*(.91+folds*.045);
    c+=vec3(.035,.13,.083)*vein+vec3(.035,.09,.062)*fleck;
    fragColor=vec4(c,vertexColor.a)*ColorModulator;
}
