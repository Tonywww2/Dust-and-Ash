#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <dustandash:outside_direction.glsl>

in vec3 Position;
in vec4 Color;

out vec3 direction;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    direction = outsideDirection(Position, gl_Position, ProjMat);
    vertexColor = Color;
}
