/*
 * Neutron 
 * 
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 *
 *  You may not use this file except in compliance with at least one of
 *  the above two licenses.
 *
 *  You may obtain a copy of the LGPL at
 *      http://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
 *
 *  You may obtain a copy of the AL at
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the LGPL or the AL for the specific language governing permissions and
 *  limitations.
 * 
 * Contributor(s): 
 *   3GLab
 *   Andres Navarro
 */

package org.neutron.device.j2se;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.HashMap;

import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

import org.neutron.device.Device;
import org.neutron.device.DeviceFactory;
import org.neutron.device.j2se.J2SEGraphicsSurface;
import org.neutron.graphics3d.spi.DirectFrameSurface;

public class J2SEDisplayGraphics extends javax.microedition.lcdui.Graphics implements DirectFrameSurface {

    private static final int COLOR_CACHE_SIZE = 1024;
    private static final int COLOR_CACHE_MASK = COLOR_CACHE_SIZE - 1;
    private final int[] colorCacheKeys = new int[COLOR_CACHE_SIZE];
    private final Color[] colorCacheValues = new Color[COLOR_CACHE_SIZE];
    private final boolean[] colorCachePresent = new boolean[COLOR_CACHE_SIZE];

    private int lastColorRGB = -1;
    private Color lastColor = null;

    private final int[] triX = new int[3];
    private final int[] triY = new int[3];

    private J2SEGraphicsSurface graphicsSurface;
    
    private java.awt.Graphics2D g;

    private int color = 0;
    
    // Access to the AWT clip is expensive in memory allocation 
    private Rectangle clip;

    private javax.microedition.lcdui.Font currentFont = javax.microedition.lcdui.Font.getDefaultFont();
    
	private int strokeStyle = SOLID;

    private java.awt.image.RGBImageFilter filter = null;

    public J2SEDisplayGraphics(J2SEGraphicsSurface graphicsSurface) {
    	this.graphicsSurface = graphicsSurface;
    	
        this.g = graphicsSurface != null ? graphicsSurface.getGraphics() : null;
        if (this.g != null) {
            this.clip = this.g.getClipBounds();
        }
        if (this.clip == null) {
            if (graphicsSurface != null && graphicsSurface.getImage() != null) {
                this.clip = new Rectangle(0, 0, graphicsSurface.getImage().getWidth(), graphicsSurface.getImage().getHeight());
            } else {
                this.clip = new Rectangle(0, 0, 0, 0);
            }
        }

        Device device = DeviceFactory.getDevice();
        if (device != null) {
            J2SEFontManager fontManager = (J2SEFontManager) device.getFontManager();
            if (fontManager != null) {
                J2SEFont tmpFont = (J2SEFont) fontManager.getFont(currentFont);
                if (tmpFont != null) {
                    this.g.setFont(tmpFont.getFont());
                }
                if (fontManager.getAntialiasing()) {
                    this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                } else {
                    this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                }
            }

            J2SEDeviceDisplay display = (J2SEDeviceDisplay) device.getDeviceDisplay();
            if (display != null) {
                if (display.isColor()) {
                    if (display.backgroundColor != null && display.foregroundColor != null &&
                            (display.backgroundColor.getRed() != 255 || display.backgroundColor.getGreen() != 255 || display.backgroundColor.getBlue() != 255 ||
                            display.foregroundColor.getRed() != 0 || display.foregroundColor.getGreen() != 0 || display.foregroundColor.getBlue() != 0)) {
                        this.filter = new RGBImageFilter();
                    }
                } else {
                    if (display.numColors() == 2) {
                        this.filter = new BWImageFilter();
                    } else {
                        this.filter = new GrayImageFilter();
                    }
                }
            }
        }
    }

    public int getColor() {
        return color;
    }

    public void setColor(int RGB) {
        color = RGB;
        if (RGB == lastColorRGB && lastColor != null) {
            g.setColor(lastColor);
            return;
        }

        Color awtColor;
        if (filter != null) {
            awtColor = new Color(filter.filterRGB(0, 0, color));
        } else {
            int slot = (RGB ^ (RGB >>> 16)) & COLOR_CACHE_MASK;
            if (colorCachePresent[slot] && colorCacheKeys[slot] == RGB) {
                awtColor = colorCacheValues[slot];
            } else {
                awtColor = new Color(RGB);
                colorCacheKeys[slot] = RGB;
                colorCacheValues[slot] = awtColor;
                colorCachePresent[slot] = true;
            }
        }
        lastColorRGB = RGB;
        lastColor = awtColor;
        g.setColor(awtColor);
    }

    java.awt.Graphics2D getAwtGraphics() {
        return g;
    }

    void setFilter(java.awt.image.RGBImageFilter filter) {
        this.filter = filter;
    }

    public javax.microedition.lcdui.Font getFont() {
        return currentFont;
    }

    public void setFont(javax.microedition.lcdui.Font font) {
        currentFont = font;
        J2SEFont tmpFont = (J2SEFont) ((J2SEFontManager) DeviceFactory.getDevice().getFontManager())
                .getFont(currentFont);
        g.setFont(tmpFont.getFont());
    }
    
	
	public int getStrokeStyle() {
		return strokeStyle;
	}

	public void setStrokeStyle(int style) {
		if (style != SOLID && style != DOTTED) {
			throw new IllegalArgumentException();
		}
	
		this.strokeStyle = style;
	}

    public void clipRect(int x, int y, int width, int height) {
        g.clipRect(x, y, width, height);
        clip = g.getClipBounds();
        if (clip == null) {
            clip = new Rectangle(0, 0, 0, 0);
        }
    }

    public void setClip(int x, int y, int width, int height) {
        g.setClip(x, y, width, height);
        if (clip == null) {
            clip = new Rectangle(x, y, width, height);
        } else {
            clip.x = x;
            clip.y = y;
            clip.width = width;
            clip.height = height;
        }
    }

    public int getClipX() {
        return clip.x;
    }

    public int getClipY() {
        return clip.y;
    }

    public int getClipHeight() {
        return clip.height;
    }

    public int getClipWidth() {
        return clip.width;
    }

    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        g.drawArc(x, y, width, height, startAngle, arcAngle);
    }

    public void drawImage(Image img, int x, int y, int anchor) {
        int newx = x;
        int newy = y;

        if (anchor == 0) {
            anchor = javax.microedition.lcdui.Graphics.TOP | javax.microedition.lcdui.Graphics.LEFT;
        }

        if ((anchor & javax.microedition.lcdui.Graphics.RIGHT) != 0) {
            newx -= img.getWidth();
        } else if ((anchor & javax.microedition.lcdui.Graphics.HCENTER) != 0) {
            newx -= img.getWidth() / 2;
        }
        if ((anchor & javax.microedition.lcdui.Graphics.BOTTOM) != 0) {
            newy -= img.getHeight();
        } else if ((anchor & javax.microedition.lcdui.Graphics.VCENTER) != 0) {
            newy -= img.getHeight() / 2;
        }

        if (img.isMutable()) {
            g.drawImage(((J2SEMutableImage) img).getImage(), newx, newy, null);
        } else {
            g.drawImage(((J2SEImmutableImage) img).getImage(), newx, newy, null);
        }
    }

    public void drawLine(int x1, int y1, int x2, int y2) {
        g.drawLine(x1, y1, x2, y2);
    }

    public void drawRect(int x, int y, int width, int height) {
        drawLine(x, y, x + width, y);
        drawLine(x + width, y, x + width, y + height);
        drawLine(x + width, y + height, x, y + height);
        drawLine(x, y + height, x, y);
    }

    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        g.drawRoundRect(x, y, width, height, arcWidth, arcHeight);
    }

    public void drawString(String str, int x, int y, int anchor) {
        int newx = x;
        int newy = y;

        if (anchor == 0) {
            anchor = javax.microedition.lcdui.Graphics.TOP | javax.microedition.lcdui.Graphics.LEFT;
        }

        FontMetrics fm = g.getFontMetrics();
        if ((anchor & javax.microedition.lcdui.Graphics.TOP) != 0) {
            newy += fm.getAscent();
        } else if ((anchor & javax.microedition.lcdui.Graphics.BOTTOM) != 0) {
            newy -= fm.getDescent();
        }
        int strWidth = -1;
        if ((anchor & javax.microedition.lcdui.Graphics.HCENTER) != 0) {
            strWidth = fm.stringWidth(str);
            newx -= strWidth / 2;
        } else if ((anchor & javax.microedition.lcdui.Graphics.RIGHT) != 0) {
            strWidth = fm.stringWidth(str);
            newx -= strWidth;
        }

        g.drawString(str, newx, newy);

        if ((currentFont.getStyle() & javax.microedition.lcdui.Font.STYLE_UNDERLINED) != 0) {
            if (strWidth < 0) {
                strWidth = fm.stringWidth(str);
            }
            g.drawLine(newx, newy + 1, newx + strWidth, newy + 1);
        }
    }

    public void drawSubstring(String str, int offset, int len, int x, int y, int anchor) {
    	drawString(str.substring(offset, offset + len), x, y, anchor);
    }

    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        g.fillArc(x, y, width, height, startAngle, arcAngle);
    }

    public void fillRect(int x, int y, int width, int height) {
        g.fillRect(x, y, width, height);
    }

    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        g.fillRoundRect(x, y, width, height, arcWidth, arcHeight);
    }

    public void translate(int x, int y) {
        super.translate(x, y);
        g.translate(x, y);
        clip.x -= x;
        clip.y -= y;
    }

    // Andres Navarro
    public void drawRegion(Image src, int x_src, int y_src, int width, int height, int transform, int x_dst, int y_dst,
            int anchor) {

        // may throw NullPointerException, this is ok
        if (x_src + width > src.getWidth() || y_src + height > src.getHeight() || width < 0 || height < 0 || x_src < 0
                || y_src < 0)
            throw new IllegalArgumentException("Area out of Image");

        // this cannot be done on the same image we are drawing
        // check this if the implementation of getGraphics change so
        // as to return different Graphic Objects on each call to
        // getGraphics
        if (src.isMutable() && src.getGraphics() == this)
            throw new IllegalArgumentException("Image is source and target");

        java.awt.Image img;

        if (src.isMutable()) {
            img = ((J2SEMutableImage) src).getImage();
        } else {
            img = ((J2SEImmutableImage) src).getImage();
        }

        int dW = width, dH = height;
        if (transform == Sprite.TRANS_ROT90 || transform == Sprite.TRANS_ROT270 
                || transform == Sprite.TRANS_MIRROR_ROT90 || transform == Sprite.TRANS_MIRROR_ROT270) {
            dW = height;
            dH = width;
        }

        // process anchor and correct x and y _dest
        // vertical
        boolean badAnchor = false;

        if (anchor == 0) {
            anchor = TOP | LEFT;
        }

        if ((anchor & 0x7f) != anchor || (anchor & BASELINE) != 0)
            badAnchor = true;

        if ((anchor & TOP) != 0) {
            if ((anchor & (VCENTER | BOTTOM)) != 0)
                badAnchor = true;
        } else if ((anchor & BOTTOM) != 0) {
            if ((anchor & VCENTER) != 0)
                badAnchor = true;
            else {
                y_dst -= dH;
            }
        } else if ((anchor & VCENTER) != 0) {
            y_dst -= dH / 2;
        } else {
            // no vertical anchor
            badAnchor = true;
        }

        // horizontal
        if ((anchor & LEFT) != 0) {
            if ((anchor & (HCENTER | RIGHT)) != 0)
                badAnchor = true;
        } else if ((anchor & RIGHT) != 0) {
            if ((anchor & HCENTER) != 0)
                badAnchor = true;
            else {
                x_dst -= dW;
            }
        } else if ((anchor & HCENTER) != 0) {
            x_dst -= dW / 2;
        } else {
            // no horizontal anchor
            badAnchor = true;
        }

        if (badAnchor)
            throw new IllegalArgumentException("Bad Anchor");

        // FAST-PATH: Direct draw without AffineTransform allocations when untransformed
        if (transform == Sprite.TRANS_NONE) {
            g.drawImage(img, x_dst, y_dst, x_dst + width, y_dst + height, x_src, y_src, x_src + width, y_src + height, null);
            return;
        }

        java.awt.geom.AffineTransform t = new java.awt.geom.AffineTransform();
        switch (transform) {
        case Sprite.TRANS_ROT90: {
            t.translate((double) height, 0);
            t.rotate(Math.PI / 2);
            break;
        }
        case Sprite.TRANS_ROT180: {
            t.translate(width, height);
            t.rotate(Math.PI);
            break;
        }
        case Sprite.TRANS_ROT270: {
            t.translate(0, width);
            t.rotate(Math.PI * 3 / 2);
            break;
        }
        case Sprite.TRANS_MIRROR: {
            t.translate(width, 0);
            t.scale(-1, 1);
            break;
        }
        case Sprite.TRANS_MIRROR_ROT90: {
            t.translate((double) height, 0);
            t.rotate(Math.PI / 2);
            t.translate((double) width, 0);
            t.scale(-1, 1);
            break;
        }
        case Sprite.TRANS_MIRROR_ROT180: {
            t.translate(width, 0);
            t.scale(-1, 1);
            t.translate(width, height);
            t.rotate(Math.PI);
            break;
        }
        case Sprite.TRANS_MIRROR_ROT270: {
            t.translate(0, width);
            t.rotate(Math.PI * 3 / 2);
            t.translate(width, 0);
            t.scale(-1, 1);
            break;
        }
        default:
            throw new IllegalArgumentException("Bad transform");
        }

        java.awt.geom.AffineTransform savedT = g.getTransform();

        g.translate(x_dst, y_dst);
        g.transform(t);

        g.drawImage(img, 0, 0, width, height, x_src, y_src, x_src + width, y_src + height, null);

        // return to saved
        g.setTransform(savedT);
    }

    public void drawRGB(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height,
            boolean processAlpha) {
        if (rgbData == null)
            throw new NullPointerException();

        if (width == 0 || height == 0) {
            return;
        }

        int l = rgbData.length;

        if (width < 0 || height < 0 || offset < 0 || offset >= l
                || (scanlength >= 0 && offset + (height - 1) * scanlength + width - 1 >= l)
                || (scanlength < 0 && (offset + (height - 1) * scanlength < 0 || offset + width - 1 >= l)))
            throw new ArrayIndexOutOfBoundsException();
        
        // Zero-allocation coordinate clipping
        int x0 = Math.max(x, clip.x);
        int y0 = Math.max(y, clip.y);
        int x1 = Math.min(x + width, clip.x + clip.width);
        int y1 = Math.min(y + height, clip.y + clip.height);
        if (x0 >= x1 || y0 >= y1) {
            return;
        }

        int[] imageData = graphicsSurface.getImageData();
        int surfaceWidth = graphicsSurface.getImage().getWidth();
        int surfaceHeight = graphicsSurface.getImage().getHeight();
        int tx = getTranslateX();
        int ty = getTranslateY();

        int sx0 = Math.max(0, x0 + tx);
        int sy0 = Math.max(0, y0 + ty);
        int sx1 = Math.min(surfaceWidth, x1 + tx);
        int sy1 = Math.min(surfaceHeight, y1 + ty);
        if (sx0 >= sx1 || sy0 >= sy1) {
            return;
        }

        int imageDataStart = sy0 * surfaceWidth;
        int rgbStart = offset + (sy0 - ty - y) * scanlength;
        int rowLen = sx1 - sx0;
        int colOffset = sx0 - tx - x;

        for (int r = sy0; r < sy1; ++r) {
            if (processAlpha) {
                for (int col = 0; col < rowLen; ++col) {
                    blendPixel(imageData, imageDataStart + sx0 + col, rgbData[rgbStart + colOffset + col]);
                }
            } else {
                System.arraycopy(rgbData, rgbStart + colOffset, imageData, imageDataStart + sx0, rowLen);
            }
            imageDataStart += surfaceWidth;
            rgbStart += scanlength;
        }
    }
    
    public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3) {
        triX[0] = x1;
        triX[1] = x2;
        triX[2] = x3;
        triY[0] = y1;
        triY[1] = y2;
        triY[2] = y3;

        g.fillPolygon(triX, triY, 3);
    }

    public void copyArea(int x_src, int y_src, int width, int height, int x_dest, int y_dest, int anchor) {

        // TODO check for Graphics Object size and
        // that this is not the Graphics representing the Screen
        if (width <= 0 || height <= 0)
            return;//?? is this ok or should i throw IllegalArgument?

        // process anchor and correct x and y _dest
        // vertical
        boolean badAnchor = false;
        if ((anchor & 0x7f) != anchor || (anchor & BASELINE) != 0)
            badAnchor = true;

        if ((anchor & TOP) != 0) {
            if ((anchor & (VCENTER | BOTTOM)) != 0)
                badAnchor = true;
        } else if ((anchor & BOTTOM) != 0) {
            if ((anchor & VCENTER) != 0)
                badAnchor = true;
            else {
                y_dest -= height - 1;
            }
        } else if ((anchor & VCENTER) != 0) {
            y_dest -= (height - 1) >>> 1;
        } else {
            // no vertical anchor
            badAnchor = true;
        }

        // horizontal
        if ((anchor & LEFT) != 0) {
            if ((anchor & (HCENTER | RIGHT)) != 0)
                badAnchor = true;
        } else if ((anchor & RIGHT) != 0) {
            if ((anchor & HCENTER) != 0)
                badAnchor = true;
            else {
                x_dest -= width;
            }
        } else if ((anchor & HCENTER) != 0) {
            x_dest -= (width - 1) >>> 1;
        } else {
            // no horizontal anchor
            badAnchor = true;
        }

        if (badAnchor)
            throw new IllegalArgumentException("Bad Anchor");

        g.copyArea(x_src, y_src, width, height, x_dest - x_src, y_dest - y_src);
    }

    public J2SEGraphicsSurface getGraphicsSurface() {
        return graphicsSurface;
    }

    @Override
    public int[] getImageData() {
        return graphicsSurface != null ? graphicsSurface.getImageData() : null;
    }

    @Override
    public int getWidth() {
        return graphicsSurface != null ? graphicsSurface.getWidth() : 0;
    }

    @Override
    public int getHeight() {
        return graphicsSurface != null ? graphicsSurface.getHeight() : 0;
    }

    private void blendPixel(int[] destData, int destOffset, int srcARGB) {
        int srcA = srcARGB >>> 24;
        if (srcA == 0) {
            return;
        }
        if (srcA == 255) {
            destData[destOffset] = srcARGB;
            return;
        }

        int destRGB = destData[destOffset];
        int destR = (destRGB >> 16) & 0xff;
        int destG = (destRGB >> 8) & 0xff;
        int destB = destRGB & 0xff;
        int srcR = (srcARGB >> 16) & 0xff;
        int srcG = (srcARGB >> 8) & 0xff;
        int srcB = srcARGB & 0xff;

        destR += (((srcR - destR) * srcA + 128) >> 8);
        destG += (((srcG - destG) * srcA + 128) >> 8);
        destB += (((srcB - destB) * srcA + 128) >> 8);
        
        destData[destOffset] = 0xff000000 | (destR << 16) | (destG << 8) | destB;
    }

}
