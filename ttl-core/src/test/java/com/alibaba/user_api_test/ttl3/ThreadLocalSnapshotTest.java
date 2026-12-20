package com.alibaba.user_api_test.ttl3;

import com.alibaba.crr.composite.Backup;
import com.alibaba.crr.composite.Capture;
import com.alibaba.ttl3.TransmittableThreadLocal;
import com.alibaba.ttl3.transmitter.ThreadLocalTransmitRegistry;
import com.alibaba.ttl3.transmitter.Transmitter;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ThreadLocalSnapshotTest {
    @Test
    public void replayAndRestoreThreadLocals() {
        TransmittableThreadLocal<String> ttl = new TransmittableThreadLocal<>();
        CountingThreadLocal local = new CountingThreadLocal();
        ThreadLocalTransmitRegistry.registerThreadLocal(local, value -> value);
        try {
            int calls = local.hashCalls;
            ttl.set("captured");
            Capture captured = Transmitter.capture();
            ttl.set("worker");
            local.set("worker");

            Backup backup = Transmitter.replay(captured);
            assertEquals("captured", ttl.get());
            assertNull(local.get());
            Transmitter.restore(backup);
            assertEquals("worker", ttl.get());
            assertEquals("worker", local.get());

            Backup cleared = Transmitter.clear();
            assertNull(ttl.get());
            assertNull(local.get());
            Transmitter.restore(cleared);
            assertEquals("worker", ttl.get());
            assertEquals("worker", local.get());
            assertEquals(calls, local.hashCalls);
        } finally {
            ThreadLocalTransmitRegistry.unregisterThreadLocal(local);
            local.remove();
            ttl.remove();
        }
    }

    private static class CountingThreadLocal extends ThreadLocal<String> {
        int hashCalls;

        @Override
        public int hashCode() {
            hashCalls++;
            return super.hashCode();
        }
    }
}
