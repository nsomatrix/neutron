package org.neutron.graphics3d.opengl;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class MathUtilTest {

    @Test
    public void testMultiplyMMComputesFull4x4RowMajorMatrixProduct() {
        float[] a = new float[] {
                2, 0, 0, 10,
                0, 3, 0, 20,
                0, 0, 4, 30,
                0, 0, 0,  1
        };
        float[] b = new float[] {
                1, 2, 3, 4,
                5, 6, 7, 8,
                9, 10, 11, 12,
                0, 0, 0, 1
        };
        float[] out = new float[16];
        MathUtil.multiplyMM(out, a, b);

        float[] expected = new float[] {
                 2,  4,  6, 18,
                15, 18, 21, 44,
                36, 40, 44, 78,
                 0,  0,  0,  1
        };
        assertArrayEquals(expected, out, 1e-5f);
    }
}
