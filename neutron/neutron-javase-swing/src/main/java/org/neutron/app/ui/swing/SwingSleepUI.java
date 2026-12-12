/**
 *  Neutron
 *
 *  Licensed under LGPL 2.1 or Apache 2.0.
 */
package org.neutron.app.ui.swing;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.UIManager;

/**
 * SwingSleepUI provides a smooth, professional pause experience.
 * It renders a light, crisp blurred game backdrop with smooth alpha fade-in & fade-out transitions.
 */
public class SwingSleepUI {

    public enum State {
        INACTIVE,
        ENTERING,
        ACTIVE,
        EXITING
    }

    private static volatile State currentState = State.INACTIVE;
    private static volatile long transitionStartTime = 0;
    private static final long FADE_IN_DURATION = 400;  // 400ms smooth cinematic fade-in
    private static final long FADE_OUT_DURATION = 350; // 350ms smooth fade-out
    private static volatile float currentAlpha = 0.0f;
    private static final Color DOT_GREEN = new Color(46, 204, 113); // Industry standard emerald green matching statusbar and network overlay ping
    private static final Color BACKDROP_TINT = new Color(0, 0, 0, 45);
    private static final float[] VIGNETTE_DISTANCES = { 0.0f, 0.65f, 1.0f };
    private static final Color[] VIGNETTE_COLORS = {
        new Color(5, 8, 15, 20),   // Center clear
        new Color(4, 6, 12, 80),   // Mid soft shade
        new Color(2, 3, 6, 150)    // Edge gentle vignette
    };
    private static final String LOGO_RESOURCE = "/org/neutron/icon.png";
    private static final BufferedImage LOGO_IMAGE = loadLogoImage();

    private static RadialGradientPaint cachedVignettePaint;
    private static int cachedVignetteWidth = -1;
    private static int cachedVignetteHeight = -1;

    private static long cachedUptimeSeconds = -1L;
    private static String cachedUptimeText = "00m 00s";

    private static String cachedFontFamily = null;
    private static Font cachedTitleFont = null;
    private static Font cachedWakeFont = null;
    private static Font cachedPillFont = null;

    private static BufferedImage loadLogoImage() {
        try (InputStream is = SwingSleepUI.class.getResourceAsStream(LOGO_RESOURCE)) {
            return is != null ? ImageIO.read(is) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void ensureUiFonts() {
        Font sysFont = UIManager.getFont("Label.font");
        String family = (sysFont != null) ? sysFont.getFamily() : Font.SANS_SERIF;
        if (!family.equals(cachedFontFamily)) {
            cachedFontFamily = family;
            cachedTitleFont = deriveUiFont(family, 16.0f, TextAttribute.WEIGHT_BOLD, 0.08f);
            cachedWakeFont = deriveUiFont(family, 12.0f, TextAttribute.WEIGHT_MEDIUM, 0.01f);
            cachedPillFont = deriveUiFont(family, 10.5f, TextAttribute.WEIGHT_SEMIBOLD, 0.02f);
        }
    }

    private static Font deriveUiFont(String family, float size, Float weight, float tracking) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.FAMILY, family);
        attrs.put(TextAttribute.SIZE, Float.valueOf(size));
        attrs.put(TextAttribute.WEIGHT, weight);
        attrs.put(TextAttribute.TRACKING, Float.valueOf(tracking));
        return new Font(attrs);
    }

    private static BufferedImage cachedSnapshot = null;
    private static BufferedImage cachedBlurredSnapshot = null;

    public static synchronized void captureSnapshot(BufferedImage surfaceImage) {
        if (surfaceImage == null) return;
        
        int w = surfaceImage.getWidth();
        int h = surfaceImage.getHeight();
        if (w <= 0 || h <= 0) return;

        if (cachedSnapshot == null || cachedSnapshot.getWidth() != w || cachedSnapshot.getHeight() != h) {
            cachedSnapshot = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        }

        Graphics2D g2 = cachedSnapshot.createGraphics();
        g2.drawImage(surfaceImage, 0, 0, null);
        g2.dispose();

        cachedBlurredSnapshot = generateFastBlur(cachedSnapshot);

        // Reset transition clock when snapshot calculation completes so fade-in starts at t=0
        if (currentState == State.ENTERING) {
            transitionStartTime = System.currentTimeMillis();
        }
    }

    public static boolean hasSnapshot() {
        return cachedSnapshot != null;
    }

    public static synchronized void startSleep() {
        if (currentState != State.ACTIVE && currentState != State.ENTERING) {
            currentState = State.ENTERING;
            transitionStartTime = System.currentTimeMillis();
            currentAlpha = 0.0f;
        }
    }

    public static synchronized void requestWakeUp() {
        if (currentState == State.ACTIVE || currentState == State.ENTERING) {
            currentState = State.EXITING;
            transitionStartTime = System.currentTimeMillis();
        } else if (currentState == State.INACTIVE) {
            org.neutron.app.util.SleepManager.setSleepModeActive(false);
            resetSleepState();
        }
    }

    public static synchronized void resetSleepState() {
        currentState = State.INACTIVE;
        transitionStartTime = 0;
        currentAlpha = 0.0f;
        cachedSnapshot = null;
        cachedBlurredSnapshot = null;
    }

    public static boolean isTransitioning() {
        return currentState != State.INACTIVE;
    }

    public static float getCurrentAlpha() {
        return currentAlpha;
    }

    private static BufferedImage generateFastBlur(BufferedImage src) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0) return null;

        // Proportional 2x downscale preserving exact aspect ratio
        int smallW = Math.max(1, w / 2);
        int smallH = Math.max(1, h / 2);

        BufferedImage smallImg = new BufferedImage(smallW, smallH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gSmall = smallImg.createGraphics();
        gSmall.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        gSmall.drawImage(src, 0, 0, smallW, smallH, null);
        gSmall.dispose();

        int[] inPixels = ((java.awt.image.DataBufferInt) smallImg.getRaster().getDataBuffer()).getData();
        int[] outPixels = new int[smallW * smallH];

        // 3-Pass Cascaded Box Blur (Central Limit Theorem: mathematically converges to Gaussian Curve)
        int radius = 3;
        boxBlurHorizontal(inPixels, outPixels, smallW, smallH, radius);
        boxBlurVertical(outPixels, inPixels, smallW, smallH, radius);

        boxBlurHorizontal(inPixels, outPixels, smallW, smallH, radius);
        boxBlurVertical(outPixels, inPixels, smallW, smallH, radius);

        boxBlurHorizontal(inPixels, outPixels, smallW, smallH, radius);
        boxBlurVertical(outPixels, inPixels, smallW, smallH, radius);

        // Saturation / Vibrancy boost (1.3x) to keep background colors rich & luminous
        applyVibrancy(inPixels, smallW * smallH, 1.3f);

        return smallImg;
    }

    private static void applyVibrancy(int[] pixels, int length, float satBoost) {
        for (int i = 0; i < length; i++) {
            int argb = pixels[i];
            int a = argb & 0xff000000;
            int r = (argb >> 16) & 0xff;
            int g = (argb >> 8) & 0xff;
            int b = argb & 0xff;

            int luma = (int) (0.299f * r + 0.587f * g + 0.114f * b);

            int newR = (int) (luma + satBoost * (r - luma));
            int newG = (int) (luma + satBoost * (g - luma));
            int newB = (int) (luma + satBoost * (b - luma));

            if (newR < 0) newR = 0; else if (newR > 255) newR = 255;
            if (newG < 0) newG = 0; else if (newG > 255) newG = 255;
            if (newB < 0) newB = 0; else if (newB > 255) newB = 255;

            pixels[i] = a | (newR << 16) | (newG << 8) | newB;
        }
    }

    private static void boxBlurHorizontal(int[] in, int[] out, int w, int h, int r) {
        int windowSize = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            int rowOffset = y * w;
            int aSum = 0, rSum = 0, gSum = 0, bSum = 0;

            for (int i = -r; i <= r; i++) {
                int clampedX = Math.min(Math.max(i, 0), w - 1);
                int pixel = in[rowOffset + clampedX];
                aSum += (pixel >>> 24);
                rSum += (pixel >> 16) & 0xff;
                gSum += (pixel >> 8) & 0xff;
                bSum += pixel & 0xff;
            }

            for (int x = 0; x < w; x++) {
                out[rowOffset + x] = ((aSum / windowSize) << 24)
                                   | ((rSum / windowSize) << 16)
                                   | ((gSum / windowSize) << 8)
                                   | (bSum / windowSize);

                int leftClampedX = Math.min(Math.max(x - r, 0), w - 1);
                int rightClampedX = Math.min(Math.max(x + r + 1, 0), w - 1);

                int leftPixel = in[rowOffset + leftClampedX];
                int rightPixel = in[rowOffset + rightClampedX];

                aSum += (rightPixel >>> 24) - (leftPixel >>> 24);
                rSum += ((rightPixel >> 16) & 0xff) - ((leftPixel >> 16) & 0xff);
                gSum += ((rightPixel >> 8) & 0xff) - ((leftPixel >> 8) & 0xff);
                bSum += (rightPixel & 0xff) - (leftPixel & 0xff);
            }
        }
    }

    private static void boxBlurVertical(int[] in, int[] out, int w, int h, int r) {
        int windowSize = 2 * r + 1;
        for (int x = 0; x < w; x++) {
            int aSum = 0, rSum = 0, gSum = 0, bSum = 0;

            for (int i = -r; i <= r; i++) {
                int clampedY = Math.min(Math.max(i, 0), h - 1);
                int pixel = in[clampedY * w + x];
                aSum += (pixel >>> 24);
                rSum += (pixel >> 16) & 0xff;
                gSum += (pixel >> 8) & 0xff;
                bSum += pixel & 0xff;
            }

            for (int y = 0; y < h; y++) {
                out[y * w + x] = ((aSum / windowSize) << 24)
                                 | ((rSum / windowSize) << 16)
                                 | ((gSum / windowSize) << 8)
                                 | (bSum / windowSize);

                int topClampedY = Math.min(Math.max(y - r, 0), h - 1);
                int bottomClampedY = Math.min(Math.max(y + r + 1, 0), h - 1);

                int topPixel = in[topClampedY * w + x];
                int bottomPixel = in[bottomClampedY * w + x];

                aSum += (bottomPixel >>> 24) - (topPixel >>> 24);
                rSum += ((bottomPixel >> 16) & 0xff) - ((topPixel >> 16) & 0xff);
                gSum += ((bottomPixel >> 8) & 0xff) - ((topPixel >> 8) & 0xff);
                bSum += (bottomPixel & 0xff) - (topPixel & 0xff);
            }
        }
    }

    private static float easeOutCubic(float t) {
        float f = 1.0f - t;
        return 1.0f - f * f * f;
    }

    private static void updateTransition() {
        if (currentState == State.INACTIVE) {
            currentAlpha = 0.0f;
            return;
        }

        long now = System.currentTimeMillis();
        long elapsed = now - transitionStartTime;

        if (currentState == State.ENTERING) {
            float progress = Math.min(1.0f, (float) elapsed / FADE_IN_DURATION);
            currentAlpha = easeOutCubic(progress);
            if (progress >= 1.0f) {
                currentState = State.ACTIVE;
                currentAlpha = 1.0f;
            }
        } else if (currentState == State.EXITING) {
            float progress = Math.min(1.0f, (float) elapsed / FADE_OUT_DURATION);
            currentAlpha = easeOutCubic(1.0f - progress);
            if (progress >= 1.0f || currentAlpha <= 0.01f) {
                currentAlpha = 0.0f;
                currentState = State.INACTIVE;
                org.neutron.app.util.SleepManager.setSleepModeActive(false);
                resetSleepState();
            }
        }
    }

    public static void paintScreensaver(Graphics g, int width, int height) {
        updateTransition();

        if (currentAlpha <= 0.001f) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, currentAlpha));

            // 1. Draw Crisp Light Blurred Game Snapshot
            if (cachedBlurredSnapshot != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(cachedBlurredSnapshot, 0, 0, width, height, null);
            } else {
                Color panelBg = UIManager.getColor("Panel.background");
                if (panelBg == null) panelBg = new Color(20, 24, 32);
                g2.setColor(panelBg);
                g2.fillRect(0, 0, width, height);
            }

            // 2. Ultra-Light Dark Tint Layer (keeps game frame vibrant & clear)
            g2.setColor(BACKDROP_TINT);
            g2.fillRect(0, 0, width, height);

            // 3. Soft Radial Vignette Overlay
            g2.setPaint(getVignettePaint(width, height));
            g2.fillRect(0, 0, width, height);

            // 4. Center Content (Branding Title, System Uptime & Pulsing Wake Prompt)
            drawSleepCenterContent(g2, width, height);
        } finally {
            g2.dispose();
        }
    }

    private static synchronized RadialGradientPaint getVignettePaint(int width, int height) {
        if (cachedVignettePaint == null || cachedVignetteWidth != width || cachedVignetteHeight != height) {
            float radius = Math.max(width, height) * 0.75f;
            Point2D center = new Point2D.Float(width / 2.0f, height / 2.0f);
            cachedVignettePaint = new RadialGradientPaint(center, radius, VIGNETTE_DISTANCES, VIGNETTE_COLORS);
            cachedVignetteWidth = width;
            cachedVignetteHeight = height;
        }
        return cachedVignettePaint;
    }

    private static String getFormattedUptime() {
        try {
            long uptimeSeconds = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;
            if (uptimeSeconds == cachedUptimeSeconds) {
                return cachedUptimeText;
            }

            long seconds = uptimeSeconds;
            long minutes = seconds / 60;
            long hours = minutes / 60;
            long days = hours / 24;

            String formatted;
            if (days > 0) {
                formatted = String.format("%dd %02dh %02dm", days, hours % 24, minutes % 60);
            } else if (hours > 0) {
                formatted = String.format("%02dh %02dm %02ds", hours, minutes % 60, seconds % 60);
            } else {
                formatted = String.format("%02dm %02ds", minutes, seconds % 60);
            }
            cachedUptimeSeconds = uptimeSeconds;
            cachedUptimeText = formatted;
            return formatted;
        } catch (Throwable t) {
            return "00m 00s";
        }
    }

    private static void drawSleepCenterContent(Graphics2D g2, int width, int height) {
        ensureUiFonts();
        int centerX = width / 2;
        int centerY = height / 2;

        // 1. Branding Logo (or text fallback if resource is unavailable)
        int wakeY;
        if (LOGO_IMAGE != null) {
            int logoW = LOGO_IMAGE.getWidth();
            int logoH = LOGO_IMAGE.getHeight();
            int logoX = centerX - logoW / 2;
            int logoY = centerY - 52;
            g2.drawImage(LOGO_IMAGE, logoX, logoY, null);
            wakeY = logoY + logoH + 18;
        } else {
            g2.setFont(cachedTitleFont);
            FontMetrics fmTitle = g2.getFontMetrics();
            String title = "NEUTRON";
            int titleX = centerX - fmTitle.stringWidth(title) / 2;
            int titleY = centerY - 20;

            g2.setColor(new Color(245, 247, 250, 235));
            g2.drawString(title, titleX, titleY);
            wakeY = titleY + 24;
        }

        // 2. Calmly Breathing "Tap anywhere to wake" Prompt
        long time = System.currentTimeMillis();
        float pulseAlpha = (float) (0.60 + 0.30 * Math.sin(time / 650.0));
        int alphaVal = Math.min(255, Math.max(0, (int) (240 * pulseAlpha)));

        g2.setFont(cachedWakeFont);
        FontMetrics fmWake = g2.getFontMetrics();
        String wakeText = "Tap anywhere to wake";
        int wakeX = centerX - fmWake.stringWidth(wakeText) / 2;

        g2.setColor(new Color(235, 238, 245, alphaVal));
        g2.drawString(wakeText, wakeX, wakeY);

        // 3. System Runtime Glass Pill (Matching SwingNetworkOverlay Design)
        String timeStr = getFormattedUptime();
        Font pillFont = cachedPillFont;
        g2.setFont(pillFont);
        FontMetrics fmPill = g2.getFontMetrics();

        int textWidth = fmPill.stringWidth(timeStr);
        int dotSize = 6;
        int dotGap = 6;
        int paddingX = 12;
        int capsuleWidth = textWidth + dotSize + dotGap + (paddingX * 2);
        int capsuleHeight = 22;

        int pillX = centerX - capsuleWidth / 2;
        int pillY = wakeY + 18;

        // Glass Pill Fill & Border
        g2.setColor(new Color(15, 18, 26, 170));
        g2.fillRoundRect(pillX, pillY, capsuleWidth, capsuleHeight, capsuleHeight, capsuleHeight);
        g2.setColor(new Color(255, 255, 255, 38));
        g2.drawRoundRect(pillX, pillY, capsuleWidth, capsuleHeight, capsuleHeight, capsuleHeight);

        // Active Pulse Dot (Emerald green matching statusbar and network overlay ping)
        int dotX = pillX + paddingX;
        int dotY = pillY + (capsuleHeight - dotSize) / 2;
        g2.setColor(DOT_GREEN);
        g2.fillOval(dotX, dotY, dotSize, dotSize);

        // Time String (No explicit UPTIME label)
        int textX = dotX + dotSize + dotGap;
        int textY = pillY + (capsuleHeight + fmPill.getAscent() - fmPill.getDescent()) / 2;
        g2.setColor(new Color(225, 225, 225, 230));
        g2.drawString(timeStr, textX, textY);
    }
}
