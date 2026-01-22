package aero.view.model;

import org.joml.Vector3f;

public record Vertex(Vector3f pos, Vector3f color, Vector3f normal) {
    // 3 pos + 3 color + 3 normal = 9 float * 4 byte = 36 byte
    public static final int SIZEOF = (3 + 3 + 3) * Float.BYTES;
}