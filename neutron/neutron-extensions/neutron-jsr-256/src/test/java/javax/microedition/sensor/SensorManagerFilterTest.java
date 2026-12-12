package javax.microedition.sensor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SensorManagerFilterTest {

    @Test(expected = NullPointerException.class)
    public void testFindSensorsByUrlRejectsNull() {
        SensorManager.findSensors((String) null);
    }

    @Test
    public void testFindSensorsByUrlFiltersByQuantity() {
        SensorInfo[] none = SensorManager.findSensors("sensor:nonexistent_xyz");
        assertNotNull(none);
        assertEquals(0, none.length);

        SensorInfo[] accel = SensorManager.findSensors("sensor:acceleration");
        assertNotNull(accel);
        assertTrue(accel.length > 0);
    }
}

