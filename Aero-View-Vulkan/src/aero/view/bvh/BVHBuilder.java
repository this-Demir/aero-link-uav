package aero.view.bvh;

import aero.view.model.Hittable;
import aero.view.math.Vec3;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

public class BVHBuilder {


    public static Hittable build(List<Hittable> sceneObjects) {
        if (sceneObjects == null || sceneObjects.isEmpty()) {
            throw new IllegalArgumentException("BVH için liste boş olamaz.");
        }
        System.out.println("LOG: BVH inşası başlıyor: " + sceneObjects.size() + " obje.");

        List<Hittable> mutableObjects = new ArrayList<>(sceneObjects);
        long start = System.nanoTime();

        Hittable root = buildRecursive(mutableObjects, 0, mutableObjects.size());

        double ms = (System.nanoTime() - start) / 1_000_000.0;
        System.out.println(String.format("LOG: BVH %.2f ms sürede tamamlandı.", ms));

        return root;
    }

    private static Hittable buildRecursive(List<Hittable> objects, int start, int end) {
        int n = end - start;

        if (n == 1) {
            return objects.get(start);
        }

        int axis = ThreadLocalRandom.current().nextInt(0, 3);
        Comparator<Hittable> comparator = getComparator(axis);

        Hittable left;
        Hittable right;

        if (n == 2) {
            if (comparator.compare(objects.get(start), objects.get(start + 1)) < 0) {
                left = objects.get(start);
                right = objects.get(start + 1);
            } else {
                left = objects.get(start + 1);
                right = objects.get(start);
            }
        } else {
            objects.subList(start, end).sort(comparator);
            int mid = start + n / 2;
            left = buildRecursive(objects, start, mid);
            right = buildRecursive(objects, mid, end);
        }

        AABB boxLeft = left.boundingBox();
        AABB boxRight = right.boundingBox();
        AABB bbox = AABB.surroundingBox(boxLeft, boxRight);

        return new BVHNode(left, right, bbox);
    }

    private static Comparator<Hittable> getComparator(int axis) {
        return (a, b) -> {
            AABB boxA = a.boundingBox();
            AABB boxB = b.boundingBox();
            double centerA = (boxA.min.get(axis) + boxA.max.get(axis)) / 2.0;
            double centerB = (boxB.min.get(axis) + boxB.max.get(axis)) / 2.0;
            return Double.compare(centerA, centerB);
        };
    }
}