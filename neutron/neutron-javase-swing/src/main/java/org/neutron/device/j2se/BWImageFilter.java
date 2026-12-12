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

import java.awt.image.RGBImageFilter;

import org.neutron.device.DeviceFactory;



public class BWImageFilter extends RGBImageFilter
{

  private final double Yr, Yg, Yb;
  private final int bgRgb;
  private final int fgRgb;


  public BWImageFilter ()
	{
    this(0.2126d, 0.7152d, 0.0722d);
  }


  public BWImageFilter (double Yr, double Yg, double Yb)
	{
    this.Yr = Yr;
    this.Yg = Yg;
    this.Yb = Yb;
    canFilterIndexColorModel = true;
    int bg = 0xFFFFFF;
    int fg = 0x000000;
    if (DeviceFactory.getDevice() != null && DeviceFactory.getDevice().getDeviceDisplay() != null) {
      J2SEDeviceDisplay disp = (J2SEDeviceDisplay) DeviceFactory.getDevice().getDeviceDisplay();
      if (disp.getBackgroundColor() != null) {
        bg = disp.getBackgroundColor().getRGB();
      }
      if (disp.getForegroundColor() != null) {
        fg = disp.getForegroundColor().getRGB();
      }
    }
    this.bgRgb = bg;
    this.fgRgb = fg;
  }


  public int filterRGB (int x, int y, int rgb)
	{
    int a = (rgb & 0xFF000000);
    int r = (rgb & 0x00FF0000) >>> 16;
    int g = (rgb & 0x0000FF00) >>> 8;
    int b = (rgb & 0x000000FF);
    int Y = (int)(Yr * r + Yg * g + Yb * b);
    if (Y > 127) {
	    return a | bgRgb;
		} else {
	    return a | fgRgb;
		}
  }

}

