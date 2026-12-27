#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <dustandash:outside.glsl>

in vec3 direction;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = vertexColor * ColorModulator;
    vec3 eye = vec3(CameraBlockPos & 4095) - CameraOffset;
    #ifdef OVER
    fragColor = outsideOver(color, direction, eye, GameTime * 1200.0);
    #else
    fragColor = outsideThrough(color, direction, eye, GameTime * 1200.0);
    #endif
}
