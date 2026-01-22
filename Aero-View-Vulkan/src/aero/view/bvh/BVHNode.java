package aero.view.bvh;

import aero.view.model.Hittable;


public class BVHNode implements Hittable {
    public final Hittable left;
    public final Hittable right;
    public final AABB bbox;

    public BVHNode(Hittable left, Hittable right, AABB bbox) {
        this.left = left;
        this.right = right;
        this.bbox = bbox;
    }

    @Override
    public AABB boundingBox() { return this.bbox; }
}