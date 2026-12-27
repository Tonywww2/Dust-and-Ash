#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:oit.glsl>
#include <dustandash:outside.glsl>

layout(location = 0) in vec3 direction;
layout(location = 1) in vec4 vertexColor;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

void main() {
    vec4 color = vertexColor * ColorModulator;
    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    vec3 eye = vec3(CameraBlockPos & 4095) - CameraOffset;
    #ifdef OVER
    color = outsideOver(color, direction, eye, GameTime * 1200.0);
    #else
    color = outsideThrough(color, direction, eye, GameTime * 1200.0);
    #endif
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #endif
    fragColor = color;
    #endif
}
