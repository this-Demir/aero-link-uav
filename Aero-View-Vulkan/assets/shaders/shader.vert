#version 450

layout(push_constant) uniform PushConstants {
    mat4 mvp; // Model * View * Projection
} pc;

layout(location = 0) out vec3 fragColor;

// 3D Piramit koordinatları (X, Y, Z)
vec3 positions[4] = vec3[](
vec3(0.0, -0.5, 0.0),   // Üst
vec3(0.5, 0.5, 0.5),    // Sağ alt arka
vec3(-0.5, 0.5, 0.5),   // Sol alt arka
vec3(0.0, 0.5, -0.5)    // Ön alt
);

vec3 colors[4] = vec3[](
vec3(1.0, 0.0, 0.0), vec3(0.0, 1.0, 0.0),
vec3(0.0, 0.0, 1.0), vec3(1.0, 1.0, 0.0)
);

void main() {
    gl_Position = pc.mvp * vec4(positions[gl_VertexIndex], 1.0);
    fragColor = colors[gl_VertexIndex];
}