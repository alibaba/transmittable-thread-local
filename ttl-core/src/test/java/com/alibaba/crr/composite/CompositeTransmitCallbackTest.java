package com.alibaba.crr.composite;

import com.alibaba.crr.TransmitCallback;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static java.util.Arrays.asList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompositeTransmitCallbackTest {
    private final CompositeTransmitCallback callbacks = new CompositeTransmitCallback();
    private final CompositeTransmittable composite = new CompositeTransmittable(callbacks);

    @Test
    public void retainCallbacksAcrossRegistrationChangesAndNestedClear() {
        List<String> events = new ArrayList<>();
        TransmitCallback next = new TransmitCallback() {
            @Override
            public void beforeReplay() {
                events.add("nested replay");
            }

            @Override
            public void afterRestore() {
                events.add("nested restored");
            }
        };
        TransmitCallback first = new TransmitCallback() {
            @Override
            public void beforeReplay() {
                events.add("replay");
                callbacks.unregisterCallback(this);
                callbacks.registerCallback(next);
            }

            @Override
            public void afterReplay() {
                events.add("replayed");
            }

            @Override
            public void beforeRestore() {
                events.add("restore");
            }

            @Override
            public void afterRestore() {
                events.add("restored");
            }
        };

        Capture capture = composite.capture();
        assertTrue(callbacks.registerCallback(first));
        Backup outer = composite.replay(capture);
        Backup nested = composite.clear();
        assertTrue(callbacks.unregisterCallback(next));
        composite.restore(nested);
        composite.restore(outer);
        composite.restore(composite.replay(capture));

        assertEquals(asList("replay", "replayed", "nested replay", "nested restored", "restore", "restored"), events);
    }

    @Test
    public void updateByEqualityWithoutRehashingCallbacksOnReplayOrClear() {
        class Callback implements TransmitCallback {
            final int id;
            int hashes;
            int replays;

            Callback(int id) { this.id = id; }

            @Override
            public boolean equals(Object obj) {
                return obj instanceof Callback && id == ((Callback) obj).id;
            }

            @Override
            public int hashCode() {
                hashes++;
                return id;
            }

            @Override
            public void beforeReplay() {
                replays++;
            }
        }

        Callback a = new Callback(1);
        Callback b = new Callback(2);
        Callback c = new Callback(3);
        assertTrue(callbacks.registerCallback(a));
        assertTrue(callbacks.registerCallback(b));
        assertTrue(callbacks.registerCallback(c));
        assertFalse(callbacks.registerCallback(new Callback(2)));
        assertTrue(callbacks.unregisterCallback(new Callback(2)));
        assertFalse(callbacks.unregisterCallback(b));
        int hashes = a.hashes + c.hashes;

        composite.restore(composite.replay(composite.capture()));
        composite.restore(composite.clear());

        assertEquals(2, a.replays);
        assertEquals(0, b.replays);
        assertEquals(2, c.replays);
        assertEquals(hashes, a.hashes + c.hashes);
    }
}
