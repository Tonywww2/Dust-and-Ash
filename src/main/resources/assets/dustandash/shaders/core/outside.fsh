#version 150

#moj_import <dustandash:outside.glsl>

in vec3 direction;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;
uniform vec3 Eye;
uniform float Over;

out vec4 fragColor;

void main() {
    vec4 color = vertexColor * ColorModulator;
    fragColor = Over > 0.0 ? outsideOver(color, direction, Eye, GameTime * 1200.0) : outsideThrough(color, direction, Eye, GameTime * 1200.0);
}
