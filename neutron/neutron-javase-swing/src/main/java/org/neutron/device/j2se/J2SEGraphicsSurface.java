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
 * @version $Id: J2SEGraphicsSurface.java 1907 2009-01-12 13:19:36Z neutron $
 */

package org.neutron.device.j2se;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.DataBufferInt;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.SampleModel;
import java.awt.image.SinglePixelPackedSampleModel;
import java.awt.image.WritableRaster;
import java.util.Hashtable;

import org.neutron.graphics3d.spi.DirectFrameSurface;

public class J2SEGraphicsSurface implements DirectFrameSurface {
	
    private static final DirectColorModel ALPHA_COLOR_MODEL = 
        new DirectColorModel(32, 0x00ff0000, 0x0000ff00, 0x000000ff, 0xff000000);

    private static final DirectColorModel NO_ALPHA_COLOR_MODEL = 
        new DirectColorModel(24, 0xff0000, 0x00ff00, 0x0000ff);
    
    private final int[] imageData;
	
	private final BufferedImage image;
	
	private final Graphics2D graphics;

	public J2SEGraphicsSurface(int width, int height, boolean withAlpha, int fillColor) {
        this.imageData = new int[width * height];
        DataBuffer dataBuffer = new DataBufferInt(this.imageData, width * height);            
        if (withAlpha) {
            SampleModel sampleModel = new SinglePixelPackedSampleModel(
                    DataBuffer.TYPE_INT, width, height, new int[] { 0x00ff0000, 0x0000ff00, 0x000000ff, 0xff000000 });             
            WritableRaster raster = Raster.createWritableRaster(sampleModel, dataBuffer, new Point(0,0));  
            this.image = new BufferedImage(ALPHA_COLOR_MODEL, raster, true, null);
        } else {
            SampleModel sampleModel = new SinglePixelPackedSampleModel(
                    DataBuffer.TYPE_INT, width, height, new int[] { 0xff0000, 0x00ff00, 0x0000ff });             
            WritableRaster raster = Raster.createWritableRaster(sampleModel, dataBuffer, new Point(0,0));  
            this.image = new BufferedImage(NO_ALPHA_COLOR_MODEL, raster, false, null);
        }
		this.graphics = this.image.createGraphics();
		this.graphics.setColor(new Color(fillColor, withAlpha));
		this.graphics.fillRect(0, 0, width, height);
	}

	public void dispose() {
		if (graphics != null) {
			graphics.dispose();
		}
		if (image != null) {
			image.flush();
		}
	}

	public Graphics2D getGraphics() {
		return graphics;
	}

	public BufferedImage getImage() {
		return image;
	}

	public int[] getImageData() {
		return imageData;
	}

	@Override
	public int getWidth() {
		return image != null ? image.getWidth() : 0;
	}

	@Override
	public int getHeight() {
		return image != null ? image.getHeight() : 0;
	}

}
