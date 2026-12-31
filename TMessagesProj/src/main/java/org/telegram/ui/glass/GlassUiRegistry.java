package org.telegram.ui.glass;

import org.telegram.messenger.FileLog;

/**
 * Global holder for the optional Glasmio/Compose implementation. Kept in :TMessagesProj
 * so the main module never depends on Compose or :glass-ui directly.
 */
public final class GlassUiRegistry {
    private static final String IMPL_CLASS = "org.gaygram.glass.GlasmioUiBridgeImpl";
    private static volatile GlassUiBridge bridge;

    private GlassUiRegistry() {
    }

    public static void register(GlassUiBridge implementation) {
        bridge = implementation;
    }

    public static GlassUiBridge get() {
        GlassUiBridge local = bridge;
        if (local != null) {
            return local;
        }
        synchronized (GlassUiRegistry.class) {
            local = bridge;
            if (local == null) {
                try {
                    Class<?> impl = Class.forName(IMPL_CLASS);
                    local = (GlassUiBridge) impl.getDeclaredConstructor().newInstance();
                    bridge = local;
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }
        }
        return local;
    }
}