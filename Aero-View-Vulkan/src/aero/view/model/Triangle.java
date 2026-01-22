package aero.view.model;

import aero.view.bvh.AABB;
import aero.view.math.Vec3;

public class Triangle implements Hittable {
    public final Vec3 v0, v1, v2;
    private final AABB bbox;


    public final int materialIndex;
    public final int vertexIndex;
    public final float r, g, b;
    public final float materialType; // 0.0f=Mat, 1.0f=Metal vb.

    public Triangle(Vec3 v0, Vec3 v1, Vec3 v2, int matIndex, int vertIndex,
                    float r, float g, float b, float matType) {
        this.v0 = v0; this.v1 = v1; this.v2 = v2;
        this.materialIndex = matIndex;
        this.vertexIndex = vertIndex;
        this.r = r; this.g = g; this.b = b;
        this.materialType = matType;
        this.bbox = calculateBoundingBox();
    }

    @Override
    public AABB boundingBox() { return this.bbox; }

    private AABB calculateBoundingBox() {
        Vec3 min = Vec3.min(v0, Vec3.min(v1, v2));
        Vec3 max = Vec3.max(v0, Vec3.max(v1, v2));

        double epsilon = 0.0001;
        if (max.x - min.x < epsilon) max = max.add(new Vec3(epsilon, 0, 0));
        if (max.y - min.y < epsilon) max = max.add(new Vec3(0, epsilon, 0));
        if (max.z - min.z < epsilon) max = max.add(new Vec3(0, 0, epsilon));

        return new AABB(min, max);
    }
}