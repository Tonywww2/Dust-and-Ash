#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 place;
layout(location = 1) out vec2 across;
layout(location = 2) flat out vec4 code;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    place = UV0;
    across = gl_Position.xy / vec2(ProjMat[0][0], abs(ProjMat[1][1]));
    code = Color;
}
