package aero.view.core;

import aero.view.math.Vec3;
import aero.view.model.UavState;

public class Camera {
    private Vec3 origin;
    private Vec3 lowerLeftCorner;
    private Vec3 horizontal;
    private Vec3 vertical;

    private final float followDistance = 8.0f;
    private final float followHeight = 2.5f;
    private final double vfov = 50.0;

    public Camera() {
        this.origin = new Vec3(0, 3.5, -5);
        recalculateVectors(this.origin, new Vec3(0,0,0), new Vec3(0,1,0), 16.0f/9.0f);
    }

    public void updateFromState(UavState uav, float aspectRatio) {
        if (uav == null) return;

        double headingRad = Math.toRadians(uav.heading());
        double pitchRad   = Math.toRadians(uav.pitch());
        double rollRad    = Math.toRadians(uav.roll());

        // Heading'e göre arkada dur.
        double camX = -Math.sin(headingRad) * followDistance;
        double camZ = -Math.cos(headingRad) * followDistance;

        // Pitch Efekti: Uçak burnunu kaldırırsa, kamera kuyrukla birlikte aşağı iner.
        // Pitch'i takip etmesi için (followDistance * sin(pitch)) kadar yörüngeyi büküyoruz.
        double verticalOffset = Math.sin(pitchRad) * followDistance;
        double camY = followHeight - verticalOffset;

        this.origin = new Vec3(camX, camY, camZ);

        // 2. BAKIŞ HEDEFİ (LookAt)
        // Uçağın tam merkezine değil, hafifçe gövdesine bakalım (0.5 birim yukarı).
        Vec3 lookAt = new Vec3(0, 0.5, 0);

        // 3. ROLL EFEKTİ (Up Vector)
        // Uçak yattığında kamera da yatsın.
        double upX = Math.sin(rollRad);
        double upY = Math.cos(rollRad);
        Vec3 vUp = new Vec3(upX, upY, 0).normalize();

        // 4. Viewport Hesapla
        recalculateVectors(this.origin, lookAt, vUp, aspectRatio);
    }

    private void recalculateVectors(Vec3 lookFrom, Vec3 lookAt, Vec3 vUp, float aspectRatio) {
        double theta = Math.toRadians(vfov);
        double h = Math.tan(theta / 2.0);
        double viewportHeight = 2.0 * h;
        double viewportWidth = aspectRatio * viewportHeight;

        Vec3 w = Vec3.unitVector(lookFrom.sub(lookAt)); // Geri
        Vec3 u = Vec3.unitVector(Vec3.cross(vUp, w));   // Sağ
        Vec3 v = Vec3.cross(w, u);                      // Yukarı

        this.horizontal = u.multiply(viewportWidth);
        this.vertical = v.multiply(viewportHeight);

        this.lowerLeftCorner = lookFrom
                .sub(horizontal.div(2.0))
                .sub(vertical.div(2.0))
                .sub(w);
    }

    public Vec3 getOrigin() { return origin; }
    public Vec3 getLowerLeft() { return lowerLeftCorner; }
    public Vec3 getHorizontal() { return horizontal; }
    public Vec3 getVertical() { return vertical; }
}