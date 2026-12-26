#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <dustandash:outside.glsl>
#include <dustandash:outside_hole.glsl>

layout(location = 0) in vec2 place;
layout(location = 1) in vec2 across;
layout(location = 2) flat in vec4 code;

layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = outsideHole(place, code, across, GameTime * 1200.0);
    if (fragColor.a == 0.0) {
        discard;
    }
}
