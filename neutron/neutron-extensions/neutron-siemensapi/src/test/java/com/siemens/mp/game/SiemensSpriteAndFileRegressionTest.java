package com.siemens.mp.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.siemens.mp.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import org.junit.Test;
import org.neutron.device.Device;
import org.neutron.device.DeviceDisplay;
import org.neutron.device.DeviceFactory;

public class SiemensSpriteAndFileRegressionTest {

    private static Image stubImage(final int w, final int h) {
        return new Image() {
            @Override
            public int getWidth() { return w; }
            @Override
            public int getHeight() { return h; }
            @Override
            public Graphics getGraphics() {
                return new Graphics() {
                    @Override
                    public void drawImage(Image img, int x, int y, int anchor) {}
                };
            }
        };
    }

    @Test
    public void testSpriteCollisionUsesCollRectOffsetAndSize() {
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
            Sprite sprite = new Sprite(stubImage(20, 20), null, 1);
            sprite.setPosition(100, 100);
            sprite.setCollisionRectangle(5, 6, 10, 8);

            // Collision box is [105, 115) x [106, 114)
            assertTrue(sprite.isCollidingWithPos(105, 106));
            assertTrue(sprite.isCollidingWithPos(114, 113));
            assertFalse("Boundary right edge is exclusive", sprite.isCollidingWithPos(115, 106));
            assertFalse("Left of collx inset must not collide", sprite.isCollidingWithPos(104, 106));
        } finally {
            if (prevDevice != null) {
                DeviceFactory.setDevice(prevDevice);
            }
        }
    }

    @Test
    public void testFileReadRejectsInvalidBufferBounds() {
        File file = new File();
        int fd = file.open("test_bounds");
        try {
            byte[] buf = new byte[4];
            assertEquals(-1, file.read(fd, buf, -1, 2));
            assertEquals(-1, file.read(fd, buf, 0, -1));
            assertEquals(-1, file.read(fd, buf, 2, 3));
        } finally {
            file.close(fd);
        }
    }
}
