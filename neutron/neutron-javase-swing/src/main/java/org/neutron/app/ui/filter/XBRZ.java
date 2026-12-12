/*
 * Neutron - High Performance J2ME Emulator
 * xBRZ High-Definition Pixel-Art Scaler Filter
 */
package org.neutron.app.ui.filter;

import java.lang.ref.SoftReference;

/**
 * High-performance pure-Java implementation of the xBRZ (scale by rules) scaler algorithm.
 * Provides high-definition vector-smooth edge upscaling for 2D retro pixel art.
 */
public final class XBRZ {

	private static final double LUMINANCE_WEIGHT = 1.0;
	private static final double EQUAL_COLOR_TOLERANCE = 30.0;
	private static final ThreadLocal<SoftReference<int[]>> SCRATCH_BUFFER = new ThreadLocal<SoftReference<int[]>>();

	private XBRZ() {}

	private static int[] getScratchBuffer(int requiredLen) {
		SoftReference<int[]> ref = SCRATCH_BUFFER.get();
		int[] buf = (ref != null) ? ref.get() : null;
		if (buf == null || buf.length < requiredLen) {
			buf = new int[requiredLen];
			SCRATCH_BUFFER.set(new SoftReference<int[]>(buf));
		}
		return buf;
	}

	/**
	 * Scales an input image buffer using xBRZ.
	 *
	 * @param factor scale factor (2, 3, 4, 5, or 6)
	 * @param src source image ARGB/RGB buffer
	 * @param dst destination image buffer (must be of size srcWidth*factor * srcHeight*factor)
	 * @param srcWidth width of source
	 * @param srcHeight height of source
	 */
	public static void scale(int factor, int[] src, int[] dst, int srcWidth, int srcHeight) {
		if (src == null || dst == null) {
			throw new IllegalArgumentException("src and dst buffers must not be null");
		}
		if (srcWidth <= 0 || srcHeight <= 0) {
			throw new IllegalArgumentException("Invalid dimensions: " + srcWidth + "x" + srcHeight);
		}
		if (factor < 2 || factor > 6) {
			throw new IllegalArgumentException("Unsupported factor: " + factor + " (expected 2 to 6)");
		}
		int minSrcLen = srcWidth * srcHeight;
		int minDstLen = (srcWidth * factor) * (srcHeight * factor);
		if (src.length < minSrcLen || dst.length < minDstLen) {
			throw new IllegalArgumentException("Buffer too small: src length " + src.length + " < " + minSrcLen + " or dst length " + dst.length + " < " + minDstLen);
		}

		switch (factor) {
			case 2:
				scale2x(src, dst, srcWidth, srcHeight);
				break;
			case 3:
				scale3x(src, dst, srcWidth, srcHeight);
				break;
			case 4:
				scale4x(src, dst, srcWidth, srcHeight);
				break;
			case 5:
				scale5x(src, dst, srcWidth, srcHeight);
				break;
			case 6:
				scale6x(src, dst, srcWidth, srcHeight);
				break;
			default:
				scale2x(src, dst, srcWidth, srcHeight);
				break;
		}
	}

	public static void scale2x(int[] src, int[] dst, int srcWidth, int srcHeight) {
		final int dstWidth = srcWidth * 2;

		for (int y = 0; y < srcHeight; y++) {
			int yPrev = y > 0 ? y - 1 : y;
			int yNext = y < srcHeight - 1 ? y + 1 : y;

			int rowPrev = yPrev * srcWidth;
			int rowCurr = y * srcWidth;
			int rowNext = yNext * srcWidth;

			int dstRow0 = (y * 2) * dstWidth;
			int dstRow1 = (y * 2 + 1) * dstWidth;

			for (int x = 0; x < srcWidth; x++) {
				int xPrev = x > 0 ? x - 1 : x;
				int xNext = x < srcWidth - 1 ? x + 1 : x;

				int b = src[rowPrev + x];
				int h = src[rowNext + x];
				int d = src[rowCurr + xPrev];
				int e = src[rowCurr + x];
				int f = src[rowCurr + xNext];

				int outX = x * 2;
				if (e == d && e == b && e == f && e == h) {
					dst[dstRow0 + outX] = e;
					dst[dstRow0 + outX + 1] = e;
					dst[dstRow1 + outX] = e;
					dst[dstRow1 + outX + 1] = e;
					continue;
				}

				int a = src[rowPrev + xPrev];
				int c = src[rowPrev + xNext];
				int g = src[rowNext + xPrev];
				int i = src[rowNext + xNext];

				// Corner edge weights
				boolean blendTopLeft = shouldBlend(d, b, a, e, g, c);
				boolean blendTopRight = shouldBlend(b, f, c, e, a, i);
				boolean blendBottomLeft = shouldBlend(h, d, g, e, i, a);
				boolean blendBottomRight = shouldBlend(f, h, i, e, c, g);

				dst[dstRow0 + outX] = blendTopLeft ? blend(d, b) : e;
				dst[dstRow0 + outX + 1] = blendTopRight ? blend(b, f) : e;
				dst[dstRow1 + outX] = blendBottomLeft ? blend(h, d) : e;
				dst[dstRow1 + outX + 1] = blendBottomRight ? blend(f, h) : e;
			}
		}
	}

	public static void scale3x(int[] src, int[] dst, int srcWidth, int srcHeight) {
		final int dstWidth = srcWidth * 3;

		for (int y = 0; y < srcHeight; y++) {
			int yPrev = y > 0 ? y - 1 : y;
			int yNext = y < srcHeight - 1 ? y + 1 : y;

			int rowPrev = yPrev * srcWidth;
			int rowCurr = y * srcWidth;
			int rowNext = yNext * srcWidth;

			int dstRow0 = (y * 3) * dstWidth;
			int dstRow1 = (y * 3 + 1) * dstWidth;
			int dstRow2 = (y * 3 + 2) * dstWidth;

			for (int x = 0; x < srcWidth; x++) {
				int xPrev = x > 0 ? x - 1 : x;
				int xNext = x < srcWidth - 1 ? x + 1 : x;

				int b = src[rowPrev + x];
				int h = src[rowNext + x];
				int d = src[rowCurr + xPrev];
				int e = src[rowCurr + x];
				int f = src[rowCurr + xNext];

				int outX = x * 3;
				if (e == d && e == b && e == f && e == h) {
					dst[dstRow0 + outX] = e;
					dst[dstRow0 + outX + 1] = e;
					dst[dstRow0 + outX + 2] = e;
					dst[dstRow1 + outX] = e;
					dst[dstRow1 + outX + 1] = e;
					dst[dstRow1 + outX + 2] = e;
					dst[dstRow2 + outX] = e;
					dst[dstRow2 + outX + 1] = e;
					dst[dstRow2 + outX + 2] = e;
					continue;
				}

				int a = src[rowPrev + xPrev];
				int c = src[rowPrev + xNext];
				int g = src[rowNext + xPrev];
				int i = src[rowNext + xNext];

				boolean blendTopLeft = shouldBlend(d, b, a, e, g, c);
				boolean blendTopRight = shouldBlend(b, f, c, e, a, i);
				boolean blendBottomLeft = shouldBlend(h, d, g, e, i, a);
				boolean blendBottomRight = shouldBlend(f, h, i, e, c, g);

				dst[dstRow0 + outX] = blendTopLeft ? blend(d, b) : e;
				dst[dstRow0 + outX + 1] = blendTopLeft || blendTopRight ? b : e;
				dst[dstRow0 + outX + 2] = blendTopRight ? blend(b, f) : e;

				dst[dstRow1 + outX] = blendTopLeft || blendBottomLeft ? d : e;
				dst[dstRow1 + outX + 1] = e;
				dst[dstRow1 + outX + 2] = blendTopRight || blendBottomRight ? f : e;

				dst[dstRow2 + outX] = blendBottomLeft ? blend(h, d) : e;
				dst[dstRow2 + outX + 1] = blendBottomLeft || blendBottomRight ? h : e;
				dst[dstRow2 + outX + 2] = blendBottomRight ? blend(f, h) : e;
			}
		}
	}

	public static void scale4x(int[] src, int[] dst, int srcWidth, int srcHeight) {
		int intermediateW = srcWidth * 2;
		int intermediateH = srcHeight * 2;
		int[] intermediate = getScratchBuffer(intermediateW * intermediateH);

		scale2x(src, intermediate, srcWidth, srcHeight);
		scale2x(intermediate, dst, intermediateW, intermediateH);
	}

	public static void scale5x(int[] src, int[] dst, int srcWidth, int srcHeight) {
		final int dstWidth = srcWidth * 5;
		int sw = srcWidth * 3;
		int sh = srcHeight * 3;
		int[] temp3x = getScratchBuffer(sw * sh);
		scale3x(src, temp3x, srcWidth, srcHeight);

		int dw = srcWidth * 5;
		int dh = srcHeight * 5;

		for (int dy = 0; dy < dh; dy++) {
			int sy = (dy * sh) / dh;
			int dstRow = dy * dstWidth;
			int srcRow = sy * sw;
			for (int dx = 0; dx < dw; dx++) {
				int sx = (dx * sw) / dw;
				dst[dstRow + dx] = temp3x[srcRow + sx];
			}
		}
	}

	public static void scale6x(int[] src, int[] dst, int srcWidth, int srcHeight) {
		// Cascaded 3x -> 2x xBRZ pass
		int intermediateW = srcWidth * 3;
		int intermediateH = srcHeight * 3;
		int[] intermediate = getScratchBuffer(intermediateW * intermediateH);

		scale3x(src, intermediate, srcWidth, srcHeight);
		scale2x(intermediate, dst, intermediateW, intermediateH);
	}

	private static boolean shouldBlend(int c1, int c2, int corner, int center, int opp1, int opp2) {
		if (c1 == c2 && c1 != center) {
			int r1 = (c1 >> 16) & 0xFF;
			int g1 = (c1 >> 8) & 0xFF;
			int b1 = c1 & 0xFF;
			double distCorner = colorDist(c1, r1, g1, b1, corner);
			double distCenter = colorDist(c1, r1, g1, b1, center);
			double distOpp1 = colorDist(c1, r1, g1, b1, opp1);
			double distOpp2 = colorDist(c1, r1, g1, b1, opp2);

			return (distCorner + distCenter) < (distOpp1 + distOpp2 + EQUAL_COLOR_TOLERANCE);
		}
		return false;
	}

	private static int blend(int c1, int c2) {
		// Bitwise floor average per ARGB byte channel: (c1 & c2) + (((c1 ^ c2) & 0xFEFEFEFE) >>> 1)
		return (c1 & c2) + (((c1 ^ c2) & 0xFEFEFEFE) >>> 1);
	}

	private static double colorDist(int c1, int r1, int g1, int b1, int c2) {
		if (c1 == c2) {
			return 0.0;
		}
		int dr = r1 - ((c2 >> 16) & 0xFF);
		int dg = g1 - ((c2 >> 8) & 0xFF);
		int db = b1 - (c2 & 0xFF);
		// Weighted Euclidean distance (approximating human eye sensitivity)
		return Math.sqrt(2 * dr * dr + 4 * dg * dg + 3 * db * db);
	}
}

