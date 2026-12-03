/*
 *  Neutron 3D Wireframe Core Renderer
 *  Zero-allocation, depth-shaded icosahedron renderer for LauncherCanvas.
 */

package org.neutron.app.launcher;

import javax.microedition.lcdui.Graphics;

final class WireframeCoreRenderer {

    private static final double PHI = (1.0 + Math.sqrt(5.0)) * 0.5;
    private static final double NORM = Math.sqrt(1.0 + PHI * PHI);
    private static final double A = 1.0 / NORM;
    private static final double B = PHI / NORM;

    // 12 normalized vertices of a regular icosahedron
    private static final double[][] VERTICES = {
        { -A,  B,  0 }, {  A,  B,  0 }, { -A, -B,  0 }, {  A, -B,  0 },
        {  0, -A,  B }, {  0,  A,  B }, {  0, -A, -B }, {  0,  A, -B },
        {  B,  0, -A }, {  B,  0,  A }, { -B,  0, -A }, { -B,  0,  A }
    };

    // 30 edges connecting adjacent vertices
    private static final int[][] EDGES = {
        { 0, 11 }, { 0,  5 }, { 0,  1 }, { 0,  7 }, { 0, 10 },
        { 1,  5 }, { 5, 11 }, { 11, 10 }, { 10, 7 }, { 7,  1 },
        { 3,  9 }, { 3,  4 }, { 3,  2 }, { 3,  6 }, { 3,  8 },
        { 4,  9 }, { 9,  8 }, { 8,  6 }, { 6,  2 }, { 2,  4 },
        { 1,  9 }, { 5,  4 }, { 11, 2 }, { 10, 6 }, { 7,  8 },
        { 9,  5 }, { 4, 11 }, { 2, 10 }, { 6,  7 }, { 8,  1 }
    };

    private static final int VERTEX_COUNT = VERTICES.length;
    private static final int EDGE_COUNT = EDGES.length;

    // Pre-allocated per-frame working buffers (zero GC pressure)
    private final int[] projX = new int[VERTEX_COUNT];
    private final int[] projY = new int[VERTEX_COUNT];
    private final double[] projZ = new double[VERTEX_COUNT];
    private final int[] edgeOrder = new int[EDGE_COUNT];
    private final double[] edgeDepth = new double[EDGE_COUNT];

    // 3x3 row-major orthonormal rotation matrix (screen-space trackball, zero gimbal lock)
    private final double[] rot = new double[9];
    private double elapsed = 0.0;
    private double spinBoostX = 0.0;
    private double spinBoostY = 0.0;
    private boolean dragging = false;
    private long lastDragNanos = 0L;

    WireframeCoreRenderer() {
        for (int i = 0; i < EDGE_COUNT; i++) {
            edgeOrder[i] = i;
        }
        rot[0] = 1.0; rot[4] = 1.0; rot[8] = 1.0;
        applyScreenRotation(0.0, 0.35);
    }

    /**
     * Advances rotation and subtle breathing state using elapsed wall-clock seconds.
     */
    synchronized void update(double dtSeconds) {
        if (dtSeconds <= 0.0) {
            return;
        }
        // Clamp delta-time to avoid jumps after window minimize/sleep
        if (dtSeconds > 0.05) {
            dtSeconds = 0.05;
        }

        elapsed += dtSeconds;
        if (dragging) {
            // Decay release velocity if the pointer is held still
            double holdDecay = Math.exp(-18.0 * dtSeconds);
            spinBoostX *= holdDecay;
            spinBoostY *= holdDecay;
            return;
        }

        applyScreenRotation((0.42 + spinBoostY) * dtSeconds, (0.21 + spinBoostX) * dtSeconds);

        // Smooth exponential decay of release inertia back to calm idle speed
        double decay = Math.exp(-3.5 * dtSeconds);
        spinBoostX *= decay;
        spinBoostY *= decay;
    }

    synchronized void setDragging(boolean dragging) {
        this.dragging = dragging;
        if (dragging) {
            lastDragNanos = System.nanoTime();
            spinBoostX = 0.0;
            spinBoostY = 0.0;
        }
    }

    /**
     * Applies direct 1:1 screen-space angular delta from pointer drag and tracks release velocity.
     */
    synchronized void rotateBy(double dAngleY, double dAngleX) {
        applyScreenRotation(dAngleY, dAngleX);

        long now = System.nanoTime();
        double dt = (now - lastDragNanos) / 1_000_000_000.0;
        lastDragNanos = now;

        if (dt > 0.001 && dt < 0.1) {
            double instY = clamp(dAngleY / dt, -8.0, 8.0);
            double instX = clamp(dAngleX / dt, -8.0, 8.0);
            spinBoostY = spinBoostY * 0.5 + instY * 0.5;
            spinBoostX = spinBoostX * 0.5 + instX * 0.5;
        }
    }

    /**
     * Pre-multiplies incremental screen-space Y and X rotations into {@link #rot}
     * and re-orthonormalizes to prevent floating-point drift.
     */
    private void applyScreenRotation(double dAngleY, double dAngleX) {
        double cy = Math.cos(dAngleY);
        double sy = Math.sin(dAngleY);
        double cx = Math.cos(dAngleX);
        double sx = Math.sin(dAngleX);

        // Delta = Rx(dAngleX) * Ry(dAngleY)
        double d00 = cy;
        double d01 = 0.0;
        double d02 = sy;

        double d10 = sx * sy;
        double d11 = cx;
        double d12 = -sx * cy;

        double d20 = -cx * sy;
        double d21 = sx;
        double d22 = cx * cy;

        double r00 = rot[0], r01 = rot[1], r02 = rot[2];
        double r10 = rot[3], r11 = rot[4], r12 = rot[5];
        double r20 = rot[6], r21 = rot[7], r22 = rot[8];

        // R_new = Delta * R
        double n00 = d00 * r00 + d01 * r10 + d02 * r20;
        double n01 = d00 * r01 + d01 * r11 + d02 * r21;
        double n02 = d00 * r02 + d01 * r12 + d02 * r22;

        double n10 = d10 * r00 + d11 * r10 + d12 * r20;
        double n11 = d10 * r01 + d11 * r11 + d12 * r21;
        double n12 = d10 * r02 + d11 * r12 + d12 * r22;

        // Gram-Schmidt orthonormalization on rows 0, 1, and cross product for row 2
        double len0 = Math.sqrt(n00 * n00 + n01 * n01 + n02 * n02);
        if (len0 > 1e-12) {
            n00 /= len0; n01 /= len0; n02 /= len0;
        }
        double dot01 = n00 * n10 + n01 * n11 + n02 * n12;
        n10 -= dot01 * n00;
        n11 -= dot01 * n01;
        n12 -= dot01 * n02;
        double len1 = Math.sqrt(n10 * n10 + n11 * n11 + n12 * n12);
        if (len1 > 1e-12) {
            n10 /= len1; n11 /= len1; n12 /= len1;
        }
        double n20 = n01 * n12 - n02 * n11;
        double n21 = n02 * n10 - n00 * n12;
        double n22 = n00 * n11 - n01 * n10;

        rot[0] = n00; rot[1] = n01; rot[2] = n02;
        rot[3] = n10; rot[4] = n11; rot[5] = n12;
        rot[6] = n20; rot[7] = n21; rot[8] = n22;
    }

    /**
     * Renders the depth-sorted, depth-faded 3D wireframe centered at (cx, cy).
     */
    synchronized void render(Graphics g, int cx, int cy, int radius, int frontColor, int backColor) {
        double r00 = rot[0], r01 = rot[1], r02 = rot[2];
        double r10 = rot[3], r11 = rot[4], r12 = rot[5];
        double r20 = rot[6], r21 = rot[7], r22 = rot[8];

        // Subtle breathing scale (±2.5%)
        double scale = radius * (1.0 + 0.025 * Math.sin(elapsed * 1.3));
        double camDist = 3.2;

        // 1. Transform & perspective-project all 12 vertices
        for (int i = 0; i < VERTEX_COUNT; i++) {
            double x = VERTICES[i][0];
            double y = VERTICES[i][1];
            double z = VERTICES[i][2];

            double rx = r00 * x + r01 * y + r02 * z;
            double ry = r10 * x + r11 * y + r12 * z;
            double fz = r20 * x + r21 * y + r22 * z;

            double perspective = camDist / (camDist - fz);
            projX[i] = cx + (int) Math.round(rx * scale * perspective);
            projY[i] = cy + (int) Math.round(ry * scale * perspective);
            projZ[i] = fz;
        }

        // 2. Compute average Z depth per edge and insertion-sort back-to-front
        for (int i = 0; i < EDGE_COUNT; i++) {
            int idx = edgeOrder[i];
            int[] e = EDGES[idx];
            edgeDepth[idx] = (projZ[e[0]] + projZ[e[1]]) * 0.5;
        }
        for (int i = 1; i < EDGE_COUNT; i++) {
            int key = edgeOrder[i];
            double keyDepth = edgeDepth[key];
            int j = i - 1;
            while (j >= 0 && edgeDepth[edgeOrder[j]] > keyDepth) {
                edgeOrder[j + 1] = edgeOrder[j];
                j--;
            }
            edgeOrder[j + 1] = key;
        }

        // 3. Draw edges back-to-front with depth-based color interpolation
        for (int i = 0; i < EDGE_COUNT; i++) {
            int idx = edgeOrder[i];
            int[] e = EDGES[idx];
            double depthNorm = clamp((edgeDepth[idx] + 1.0) * 0.5, 0.0, 1.0);
            int edgeColor = blendRgb(backColor, frontColor, (float) depthNorm);
            g.setColor(edgeColor);
            g.drawLine(projX[e[0]], projY[e[0]], projX[e[1]], projY[e[1]]);
        }
    }

    private static double clamp(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static int blendRgb(int c1, int c2, float ratio) {
        if (ratio <= 0.0f) return c1;
        if (ratio >= 1.0f) return c2;
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;

        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;

        int r = (int) (r1 + (r2 - r1) * ratio);
        int g = (int) (g1 + (g2 - g1) * ratio);
        int b = (int) (b1 + (b2 - b1) * ratio);
        return (r << 16) | (g << 8) | b;
    }
}
