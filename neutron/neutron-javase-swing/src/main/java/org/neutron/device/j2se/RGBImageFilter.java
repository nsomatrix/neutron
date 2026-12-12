/*
 *  Neutron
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
 */
 
package org.neutron.device.j2se;


import org.neutron.device.DeviceFactory;
import org.neutron.device.impl.Color;



public class RGBImageFilter extends java.awt.image.RGBImageFilter
{

  private final double Rr, Rg, Rb;
  private final int bgR, bgG, bgB;
  private final int fgR, fgG, fgB;
  

  public RGBImageFilter(Color backgroundColor, Color foregroundColor)
  {
    canFilterIndexColorModel = true;
    this.bgR = backgroundColor != null ? backgroundColor.getRed() : 255;
    this.bgG = backgroundColor != null ? backgroundColor.getGreen() : 255;
    this.bgB = backgroundColor != null ? backgroundColor.getBlue() : 255;
    this.fgR = foregroundColor != null ? foregroundColor.getRed() : 0;
    this.fgG = foregroundColor != null ? foregroundColor.getGreen() : 0;
    this.fgB = foregroundColor != null ? foregroundColor.getBlue() : 0;
    this.Rr = fgR - bgR;
    this.Rg = fgG - bgG;
    this.Rb = fgB - bgB;
  }

  public RGBImageFilter()
  {
    this(DeviceFactory.getDevice() != null && DeviceFactory.getDevice().getDeviceDisplay() != null
            ? ((J2SEDeviceDisplay) DeviceFactory.getDevice().getDeviceDisplay()).getBackgroundColor() : null,
         DeviceFactory.getDevice() != null && DeviceFactory.getDevice().getDeviceDisplay() != null
            ? ((J2SEDeviceDisplay) DeviceFactory.getDevice().getDeviceDisplay()).getForegroundColor() : null);
  }


  public int filterRGB (int x, int y, int rgb)
	{
    int a = (rgb & 0xFF000000);
    int r = (rgb & 0x00FF0000) >>> 16;
    int g = (rgb & 0x0000FF00) >>> 8;
    int b = (rgb & 0x000000FF);

    if (Rr > 0) {
      r = (int) (r * Rr) / 255 + bgR;
    } else {
      r = (int) (r * -Rr) / 255 + fgR;
    }
    if (Rg > 0) {
      g = (int) (g * Rg) / 255 + bgG;
    } else {
      g = (int) (g * -Rg) / 255 + fgG;
    }
    if (Rb > 0) {
      b = (int) (b * Rb) / 255 + bgB;
    } else {
      b = (int) (b * -Rb) / 255 + fgB;
    }

    return a | (r << 16) | (g << 8) | b;
  }

}
