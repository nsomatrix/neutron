package org.neutron.jsr211;

import javax.microedition.content.Invocation;
import javax.microedition.content.Registry;
import org.junit.Test;

public class RegistrySecurityTest {

    @Test(expected = IllegalArgumentException.class)
    public void testInvokeRejectsMalformedUrl() throws Exception {
        Registry registry = Registry.getRegistry("org.example.FakeMIDlet");
        Invocation invocation = new Invocation("http://[invalid host");
        registry.invoke(invocation);
    }
}

