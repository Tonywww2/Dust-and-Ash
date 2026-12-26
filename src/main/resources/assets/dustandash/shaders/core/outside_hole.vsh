#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 place;
out vec2 across;
flat out vec4 code;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    place = UV0;
    // In pixels of the interface, from the middle of the screen
    across = gl_Position.xy / vec2(ProjMat[0][0], abs(ProjMat[1][1]));
    code = Color;
}
