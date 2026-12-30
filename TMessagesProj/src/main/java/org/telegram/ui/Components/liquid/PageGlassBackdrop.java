package org.telegram.ui.Components.liquid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.OobeAmbientDrawable;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.blur3.DownscaleScrollableNoiseSuppressor;
import org.telegram.ui.Components.blur3.ViewGroupPartRenderer;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceRenderNode;

import java.util.ArrayList;

/**
 * Real backdrop source for the native ActionBar back button glass on settings pages.
 * Records the page's ambient header gradient plus the visible list content (not just a solid
 * window colour) into the blur3 source consumed by {@code BlurredBackgroundDrawable}.
 */
public final class PageGlassBackdrop {
    private final FrameLayout root;
    private final ActionBar actionBar;
    private final Theme.ResourcesProvider resourcesProvider;
    private final OobeAmbientDrawable ambient = new OobeAmbientDrawable();
    private final RectF actionBarPosition = new RectF();
    private final ArrayList<RectF> positions = new ArrayList<>(1);

    private final BlurredBackgroundSourceRenderNode source;
    private final DownscaleScrollableNoiseSuppressor noiseSuppressor;
    private final ViewGroupPartRenderer capture;

    private boolean ambientApplied;
    private int lastDark = -1;
    private int lastFadeColor;

    public PageGlassBackdrop(Context context, FrameLayout root, RecyclerListView listView,
                             ActionBar actionBar, Theme.ResourcesProvider resourcesProvider) {
        this.root = root;
        this.actionBar = actionBar;
        this.resourcesProvider = resourcesProvider;
        // The ambient layer is recorded into the glass source on every page draw; keep it static
        // here so an animated drawable never forces continuous full-page backdrop re-recording.
        ambient.setAnimated(false);

        View ambientView = new View(context);
        ambientView.setBackground(ambient);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                AndroidUtilities.statusBarHeight + AndroidUtilities.dp(200),
                Gravity.TOP);
        root.addView(ambientView, 0, lp);

        source = Build.VERSION.SDK_INT >= 33 ? new BlurredBackgroundSourceRenderNode(null) : null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            noiseSuppressor = new DownscaleScrollableNoiseSuppressor();
            capture = new ViewGroupPartRenderer(listView, root, listView::drawChild);
            listView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                    if (noiseSuppressor != null) {
                        noiseSuppressor.onScrolled(dx, dy);
                    }
                    root.invalidate();
                }
            });
        } else {
            noiseSuppressor = null;
            capture = null;
        }
        updateAmbientColors();
    }

    public BlurredBackgroundSourceRenderNode getSource() {
        return source;
    }

    public void updateAmbientColors() {
        final boolean dark = Theme.isCurrentThemeDark();
        final int fadeColor = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);
        if (!ambientApplied || dark != (lastDark == 1) || fadeColor != lastFadeColor) {
            ambientApplied = true;
            lastDark = dark ? 1 : 0;
            lastFadeColor = fadeColor;
            ambient.updateColors(dark, fadeColor);
        }
    }

    /** Call from the root view's dispatchDraw before super.dispatchDraw. */
    public void recordSource() {
        updateAmbientColors();
        if (source == null || source.inRecording()) {
            return;
        }
        final int width = root.getMeasuredWidth();
        final int height = root.getMeasuredHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && noiseSuppressor != null && capture != null) {
            final int additionalList = AndroidUtilities.dp(48);
            actionBarPosition.set(0, -additionalList, width, actionBar.getMeasuredHeight() + additionalList);
            positions.clear();
            positions.add(actionBarPosition);
            noiseSuppressor.setupRenderNodes(positions, 1);
            noiseSuppressor.invalidateResultRenderNodes(capture, width, height);
        }
        Canvas rc = source.beginRecording(width, height);
        rc.drawColor(Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider));
        ambient.draw(rc);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && noiseSuppressor != null
                && SharedConfig.chatBlurEnabled()) {
            noiseSuppressor.draw(rc, DownscaleScrollableNoiseSuppressor.DRAW_GLASS);
        }
        source.endRecording();
    }
}
