#version 450

layout(binding = 0) uniform UniformBufferObject {
    mat4 mvp;
    mat4 model; // Işık hesabı için Model matrisine ihtiyacımız var (Engine.java'da ekleyeceğiz)
} ubo;

layout(location = 0) in vec3 inPosition;
layout(location = 1) in vec3 inColor;
layout(location = 2) in vec3 inNormal;

layout(location = 0) out vec3 fragPos;   // Yüzeyin dünyadaki pozisyonu
layout(location = 1) out vec3 fragNormal;// Yüzeyin normali
layout(location = 2) out vec3 fragColor; // Obje rengi

void main() {
    // Dünyadaki pozisyonu hesapla (Rotasyonlar dahil)
    // Not: Java tarafında UBO yapısını güncellememiz gerekecek!
    // Şimdilik basit MVP ile devam edelim, ışığı View Space'de çözeriz.

    gl_Position = ubo.mvp * vec4(inPosition, 1.0);

    fragPos = vec3(ubo.model * vec4(inPosition, 1.0));
    fragNormal = mat3(transpose(inverse(ubo.model))) * inNormal; // Normal Matrix
    fragColor = inColor;
}