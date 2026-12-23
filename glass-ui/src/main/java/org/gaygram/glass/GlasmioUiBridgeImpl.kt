package org.gaygram.glass

import android.content.Context
import android.os.Build
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import org.telegram.ui.glass.ExtensionCenterHost
import org.telegram.ui.glass.GlassUiBridge

/**
 * :glass-ui implementation of the pure-Java bridge declared in :TMessagesProj.
 * No ComposeView is cached here: each activity owns its own view, and
 * DisposeOnDetachedFromWindow releases composition when that view is detached.
 */
class GlasmioUiBridgeImpl : GlassUiBridge {
    override fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override fun createExtensionCenterView(context: Context, host: ExtensionCenterHost): View {
        return ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { ExtensionCenterScreen(host) }
        }
    }

    override fun disposeExtensionCenterView() {
    }
}