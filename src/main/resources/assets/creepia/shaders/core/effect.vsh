#version 150

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 at;
out vec2 uv;
flat out mat4 back;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    at = Position;
    uv = UV0;
    back = inverse(ProjMat * ModelViewMat);
}
