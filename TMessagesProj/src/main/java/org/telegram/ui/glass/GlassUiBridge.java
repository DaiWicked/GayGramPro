package org.telegram.ui.glass;

import android.content.Context;
import android.view.View;

/**
 * Pure Java SPI between :TMessagesProj (View/Java UI, compileSdk 36) and :glass-ui
 * (Compose/Glasmio UI, compileSdk 37.1). Implemented in :glass-ui and registered by the
 * application shell on API 31+.
 */
public interface GlassUiBridge {
    boolean isSupported();

    View createExtensionCenterView(Context context, ExtensionCenterHost host);

    void disposeExtensionCenterView();
}