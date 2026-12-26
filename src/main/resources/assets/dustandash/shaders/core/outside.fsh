#version 150

#moj_import <dustandash:outside.glsl>

in vec3 direction;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;
uniform vec3 Eye;

out vec4 fragColor;

void main() {
    fragColor = outsideThrough(vertexColor * ColorModulator, direction, Eye, GameTime * 1200.0);
}
