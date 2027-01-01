#version 150

in vec3 Position;

uniform mat4 AcModelView;
uniform mat4 AcProj;

out vec3 camspace;

void main() {
    vec4 viewPos = AcModelView * vec4(Position, 1.0);
    camspace = viewPos.xyz;
    gl_Position = AcProj * viewPos;
}
