#version 150
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;
out float vertexDistance;
out vec4 vertexColor;
out vec2 glyphCoord;
flat out ivec2 glyphExtent;
flat out ivec2 atlasOrigin;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(ModelViewMat, IViewRotMat * Position, FogShape);
    vertexColor = Color * texelFetch(Sampler2, (UV2 & 255) / 16, 0);
    ivec2 encodedUv = ivec2(UV0);
    glyphExtent = encodedUv >> 1;
    glyphCoord = vec2(encodedUv & 1) * vec2(glyphExtent);
    atlasOrigin = (UV2 >> 8) & 255;
}
