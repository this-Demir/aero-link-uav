package aero.view.bvh;

import aero.view.model.Hittable;
import aero.view.model.Triangle;
import aero.view.math.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class BVHFlattener {
    public static final int GPU_NODE_SIZE = 48;
    public final List<Triangle> flattenedTriangles;
    private int currentNodeIndex;

    public BVHFlattener() {
        this.flattenedTriangles = new ArrayList<>();
        this.currentNodeIndex = 0;
    }

    public ByteBuffer flatten(Hittable root) {
        if (root == null) throw new RuntimeException("BVH Kökü boş!");

        int nodeCount = countNodes(root);
        int bufferSize = nodeCount * GPU_NODE_SIZE;

        ByteBuffer buffer = ByteBuffer.allocateDirect(bufferSize).order(ByteOrder.LITTLE_ENDIAN);
        flattenRecursive(root, buffer);

        buffer.position(bufferSize);
        buffer.flip();
        return buffer;
    }

    private int flattenRecursive(Hittable node, ByteBuffer buffer) {
        int myIndex = currentNodeIndex++;
        int bufferPos = myIndex * GPU_NODE_SIZE;

        AABB bbox = node.boundingBox();

        writeVec3(buffer, bufferPos + 0,  bbox.min);
        writeVec3(buffer, bufferPos + 16, bbox.max);

        if (node instanceof BVHNode) {
            // İç Düğüm
            BVHNode bvh = (BVHNode) node;
            int leftIndex = flattenRecursive(bvh.left, buffer);
            int rightIndex = flattenRecursive(bvh.right, buffer);

            buffer.putInt(bufferPos + 32, leftIndex);
            buffer.putInt(bufferPos + 36, rightIndex);
        } else {
            // Yaprak (Triangle)
            Triangle tri = (Triangle) node;
            int triIndex = flattenedTriangles.size();
            flattenedTriangles.add(tri);

            buffer.putInt(bufferPos + 32, -(triIndex + 1));
            buffer.putInt(bufferPos + 36, -1);
        }
        return myIndex;
    }

    private void writeVec3(ByteBuffer buffer, int offset, Vec3 v) {
        buffer.putFloat(offset + 0, (float) v.x);
        buffer.putFloat(offset + 4, (float) v.y);
        buffer.putFloat(offset + 8, (float) v.z);
        buffer.putFloat(offset + 12, 0.0f);
    }

    private int countNodes(Hittable node) {
        if (node instanceof BVHNode) {
            return 1 + countNodes(((BVHNode) node).left) + countNodes(((BVHNode) node).right);
        }
        return 1; // Yaprak tek bir düğümdür
    }
}