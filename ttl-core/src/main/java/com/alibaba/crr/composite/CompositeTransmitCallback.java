package com.alibaba.crr.composite;

import com.alibaba.crr.TransmitCallback;
import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.alibaba.ttl3.internal.util.Utils.propagateIfFatal;

/**
 * Composite TransmitCallback.
 *
 * @author Jerry Lee (oldratlee at gmail dot com)
 * @see TransmitCallback
 */
public final class CompositeTransmitCallback {
    private static final Logger logger = Logger.getLogger(CompositeTransmitCallback.class.getName());

    private final Object registrationLock = new Object();
    // Publish a new array on each change. A backup retains the array seen by
    // beforeReplay through afterRestore, even if a callback unregisters itself.
    private volatile TransmitCallback[] snapshot = new TransmitCallback[0];

    Object beforeReplay() {
        final TransmitCallback[] callbacks = snapshot;
        for (TransmitCallback cb : callbacks) {
            try {
                cb.beforeReplay();
            } catch (Throwable t) {
                propagateIfFatal(t);
                if (logger.isLoggable(Level.WARNING)) {
                    logger.log(Level.WARNING, "exception when beforeReplay for transmittableCallback " + cb +
                            "(class " + cb.getClass().getName() + "), just ignored; cause: " + t, t);
                }
            }
        }
        return callbacks;
    }

    Object afterReplay(Object data) {
        for (TransmitCallback cb : (TransmitCallback[]) data) {
            try {
                cb.afterReplay();
            } catch (Throwable t) {
                propagateIfFatal(t);
                if (logger.isLoggable(Level.WARNING)) {
                    logger.log(Level.WARNING, "exception when afterReplay for transmittableCallback " + cb +
                            "(class " + cb.getClass().getName() + "), just ignored; cause: " + t, t);
                }
            }
        }
        return data;
    }

    Object beforeRestore(Object data) {
        for (TransmitCallback cb : (TransmitCallback[]) data) {
            try {
                cb.beforeRestore();
            } catch (Throwable t) {
                propagateIfFatal(t);
                if (logger.isLoggable(Level.WARNING)) {
                    logger.log(Level.WARNING, "exception when beforeRestore for transmittableCallback " + cb +
                            "(class " + cb.getClass().getName() + "), just ignored; cause: " + t, t);
                }
            }
        }
        return data;
    }

    void afterRestore(Object data) {
        for (TransmitCallback cb : (TransmitCallback[]) data) {
            try {
                cb.afterRestore();
            } catch (Throwable t) {
                propagateIfFatal(t);
                if (logger.isLoggable(Level.WARNING)) {
                    logger.log(Level.WARNING, "exception when afterRestore for transmittableCallback " + cb +
                            "(class " + cb.getClass().getName() + "), just ignored; cause: " + t, t);
                }
            }
        }
    }


    /**
     * Register the {@link TransmitCallback}.
     *
     * @return true if the input callback is not registered
     * @see #unregisterCallback(TransmitCallback)
     */
    public boolean registerCallback(@NonNull TransmitCallback callback) {
        synchronized (registrationLock) {
            final TransmitCallback[] current = snapshot;
            if (Arrays.asList(current).contains(callback)) return false;
            final TransmitCallback[] next = Arrays.copyOf(current, current.length + 1);
            next[current.length] = callback;
            snapshot = next;
            return true;
        }
    }

    /**
     * Unregister the {@link TransmitCallback}.
     *
     * @return true if the input callback is registered
     * @see #registerCallback(TransmitCallback)
     */
    public boolean unregisterCallback(@NonNull TransmitCallback callback) {
        synchronized (registrationLock) {
            final TransmitCallback[] current = snapshot;
            final int index = Arrays.asList(current).indexOf(callback);
            if (index < 0) return false;
            final TransmitCallback[] next = new TransmitCallback[current.length - 1];
            System.arraycopy(current, 0, next, 0, index);
            System.arraycopy(current, index + 1, next, index, next.length - index);
            snapshot = next;
            return true;
        }
    }
}
