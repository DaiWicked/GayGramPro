package org.telegram.messenger;

import android.os.Build;

import org.gaygram.glass.GlasmioUiBridgeImpl;
import org.telegram.messenger.regular.BuildConfig;
import org.telegram.ui.glass.GlassUiRegistry;

public class ApplicationLoaderImpl extends ApplicationLoader {
    @Override
    protected String onGetApplicationId() {
        return BuildConfig.APPLICATION_ID;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                GlassUiRegistry.register(new GlasmioUiBridgeImpl());
            } catch (Throwable t) {
                FileLog.e(t);
            }
        }
    }
}