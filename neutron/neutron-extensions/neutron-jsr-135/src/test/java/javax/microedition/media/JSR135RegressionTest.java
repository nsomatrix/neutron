package javax.microedition.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import org.junit.Test;
import org.neutron.device.Device;
import org.neutron.device.DeviceDisplay;
import org.neutron.device.DeviceFactory;
import org.neutron.media.audio.PCTone;

public class JSR135RegressionTest {

    private static Image stubImage(final int w, final int h) {
        return new Image() {
            @Override
            public int getWidth() { return w; }
            @Override
            public int getHeight() { return h; }
            @Override
            public Graphics getGraphics() {
                return new Graphics() {
                    @Override public void setColor(int RGB) {}
                    @Override public void fillRect(int x, int y, int width, int height) {}
                    @Override public void drawString(String str, int x, int y, int anchor) {}
                    @Override public Font getFont() { return Font.getDefaultFont(); }
                };
            }
            @Override
            public void getRGB(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height) {
                for (int r = 0; r < height; r++) {
                    for (int c = 0; c < width; c++) {
                        rgbData[offset + r * scanlength + c] = 0xFF112233;
                    }
                }
            }
        };
    }

    @Test
    public void testPCToneGeneratesExactRequestedDurationBytes() {
        PCTone tone = new PCTone();
        // 16000 Hz * 0.25s * 2 bytes/sample = 8000 bytes
        byte[] pcm = tone.generateTone(440.0, 250.0, 80.0);
        assertEquals(8000, pcm.length);
    }

    @Test
    public void testVideoCapturePlayerLifecycleAndSnapshotEncoding() throws Exception {
        final DeviceDisplay dummyDisplay = (DeviceDisplay) Proxy.newProxyInstance(
                DeviceDisplay.class.getClassLoader(),
                new Class<?>[] { DeviceDisplay.class },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("createImage".equals(method.getName()) && args != null && args.length >= 2) {
                            return stubImage((Integer) args[0], (Integer) args[1]);
                        }
                        return null;
                    }
                });
        Device dummyDevice = (Device) Proxy.newProxyInstance(
                Device.class.getClassLoader(),
                new Class<?>[] { Device.class },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getDeviceDisplay".equals(method.getName())) {
                            return dummyDisplay;
                        }
                        return null;
                    }
                });
        Device prevDevice = DeviceFactory.getDevice();
        DeviceFactory.setDevice(dummyDevice);
        try {
            VideoCapturePlayer player = new VideoCapturePlayer("capture://video");
            player.realize();
            assertEquals(Player.REALIZED, player.getState());
            player.prefetch();
            assertEquals(Player.PREFETCHED, player.getState());
            player.start();
            assertEquals(Player.STARTED, player.getState());

            VideoCaptureControl control = (VideoCaptureControl) player.getControl("VideoControl");
            assertNotNull(control);
            control.initDisplayMode(VideoCaptureControl.USE_DIRECT_VIDEO, null);
            control.setDisplaySize(64, 48);
            byte[] snapshot = control.getSnapshot(null);
            assertNotNull(snapshot);
            assertTrue("Expected non-empty JPEG snapshot", snapshot.length > 4);
            assertEquals((byte) 0xFF, snapshot[0]);
            assertEquals((byte) 0xD8, snapshot[1]);

            player.close();
            assertEquals(Player.CLOSED, player.getState());
        } finally {
            if (prevDevice != null) {
                DeviceFactory.setDevice(prevDevice);
            }
        }
    }
}
