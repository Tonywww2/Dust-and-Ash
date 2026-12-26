#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 place;
out vec2 across;
flat out vec4 code;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    place = UV0;
    across = gl_Position.xy / vec2(ProjMat[0][0], abs(ProjMat[1][1]));
    code = Color;
}
