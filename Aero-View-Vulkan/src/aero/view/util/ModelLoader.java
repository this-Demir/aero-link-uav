package aero.view.util;

import aero.view.model.Triangle;
import aero.view.math.Vec3;
import org.lwjgl.assimp.*;
import java.util.ArrayList;
import java.util.List;
import static org.lwjgl.assimp.Assimp.*;

public class ModelLoader {

    public static List<Triangle> loadModel(String path) {
        List<Triangle> triangles = new ArrayList<>();


        int flags = aiProcess_Triangulate |
                aiProcess_JoinIdenticalVertices |
                aiProcess_FlipUVs |
                aiProcess_PreTransformVertices;

        AIScene scene = aiImportFile(path, flags);

        if (scene == null || scene.mRootNode() == null) {
            System.err.println("Model yüklenemedi (" + path + "): " + aiGetErrorString());
            return triangles;
        }

        int meshCount = scene.mNumMeshes();
        for (int i = 0; i < meshCount; i++) {
            AIMesh mesh = AIMesh.create(scene.mMeshes().get(i));
            AIVector3D.Buffer vertices = mesh.mVertices();

            for (int j = 0; j < mesh.mNumFaces(); j++) {
                AIFace face = mesh.mFaces().get(j);
                if (face.mNumIndices() != 3) continue;

                int i0 = face.mIndices().get(0);
                int i1 = face.mIndices().get(1);
                int i2 = face.mIndices().get(2);

                Vec3 v0 = toVec3(vertices.get(i0));
                Vec3 v1 = toVec3(vertices.get(i1));
                Vec3 v2 = toVec3(vertices.get(i2));

                triangles.add(new Triangle(
                        v0, v1, v2,
                        0, 0,
                        0.7f, 0.7f, 0.7f, 1.0f
                ));
            }
        }

        aiReleaseImport(scene);
        return triangles;
    }

    private static Vec3 toVec3(AIVector3D v) {
        return new Vec3(v.x(), v.y(), v.z());
    }
}