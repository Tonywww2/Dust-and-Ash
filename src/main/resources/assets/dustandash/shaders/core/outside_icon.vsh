#version 150

#moj_import <dustandash:outside_direction.glsl>

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// Only 1.20.1 turns the vertices before they get here, and only there is this set
uniform mat3 IViewRotMat;

out vec3 direction;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    direction = outsideDirection(IViewRotMat * Position, gl_Position, ProjMat);
    // Whatever the game has mixed into the colour of the item
    vertexColor = vec4(0.0, 0.0, 0.0, 1.0);
}
