/*
 * Neutron Java ME Runtime Engine
 * 
 * Licensed under the Apache License, Version 2.0 or LGPL 2.1
 */
package org.neutron.graphics3d.opengl;

public final class MathUtil {
    public static final float TO_FLOAT = 1.0f / 4096.0f;
    static final float TO_RADIANS = (float) (Math.PI / 2048.0);
    static final float[] IDENTITY_AFFINE = {
            1.0f, 0.0f, 0.0f, 0.0f,
            0.0f, 1.0f, 0.0f, 0.0f,
            0.0f, 0.0f, 1.0f, 0.0f
    };

    private MathUtil() {}

    public static int uSqrt(int p) {
        if (p == 0) return 0;
        double a;
        if (p < 0) {
            if (p > 0xfffd0002) return 0xffff;
            a = p & 0xffffffffL;
        } else {
            a = p;
        }
        return (int) Math.round(Math.sqrt(a));
    }

    public static int iSin(int p) {
        double radian = p * Math.PI / 2048;
        return (int) Math.round(Math.sin(radian) * 4096);
    }

    public static int iCos(int p) {
        return iSin(p + 1024);
    }

    public static int iSqrt(int x) {
        if (x < 0) {
            throw new IllegalArgumentException("Negative arg=" + x);
        }
        if (x == 0) {
            return 0;
        }
        return (int) Math.round(Math.sqrt(x));
    }

    public static void multiplyMM(float[] m, float[] a, float[] b) {
        for (int r = 0; r < 16; r += 4) {
            float a0 = a[r], a1 = a[r + 1], a2 = a[r + 2], a3 = a[r + 3];
            m[r]     = a0 * b[0] + a1 * b[4] + a2 * b[8]  + a3 * b[12];
            m[r + 1] = a0 * b[1] + a1 * b[5] + a2 * b[9]  + a3 * b[13];
            m[r + 2] = a0 * b[2] + a1 * b[6] + a2 * b[10] + a3 * b[14];
            m[r + 3] = a0 * b[3] + a1 * b[7] + a2 * b[11] + a3 * b[15];
        }
    }

    public static float vectorLength(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    public static int clamp(int v, int min, int max) {
        return v < min ? min : v > max ? max : v;
    }
}

