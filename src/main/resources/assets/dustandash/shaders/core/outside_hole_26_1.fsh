#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <dustandash:outside.glsl>
#moj_import <dustandash:outside_hole.glsl>

in vec2 place;
in vec2 across;
flat in vec4 code;

out vec4 fragColor;

void main() {
    fragColor = outsideHole(place, code, across, GameTime * 1200.0);
    if (fragColor.a == 0.0) {
        discard;
    }
}
