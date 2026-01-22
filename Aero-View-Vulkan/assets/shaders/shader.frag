#version 450

layout(location = 0) in vec3 fragColor;
layout(location = 1) in vec3 fragNormal; // Vertex shader'dan gelen normal

layout(location = 0) out vec4 outColor;

void main() {
    // Sabit bir ışık kaynağı (Güneş tepeden vuruyor)
    vec3 lightDir = normalize(vec3(1.0, 2.0, 1.0));

    // Normal vektörü normalize et
    vec3 norm = normalize(fragNormal);

    // Diffuse (Yaygın) Işık Hesabı
    float diff = max(dot(norm, lightDir), 0.0);

    // Ortam Işığı (Ambient) - Hiç ışık almayan yerler zifiri karanlık olmasın
    vec3 ambient = 0.1 * fragColor;

    // Sonuç
    vec3 diffuse = diff * fragColor;
    vec3 result = ambient + diffuse;

    outColor = vec4(result, 1.0);
}