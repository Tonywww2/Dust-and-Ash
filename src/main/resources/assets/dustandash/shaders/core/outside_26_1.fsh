#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <dustandash:outside.glsl>

in vec3 direction;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    fragColor = outsideThrough(vertexColor * ColorModulator, direction, vec3(CameraBlockPos & 4095) - CameraOffset, GameTime * 1200.0);
}
