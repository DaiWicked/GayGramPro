/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.ViewParent;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.StateSet;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.annotation.Keep;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.BaseCell;

public class Switch extends View {

    private RectF rectF;

    private float progress;
    private ObjectAnimator checkAnimator;
    private ObjectAnimator iconAnimator;

    private boolean attachedToWindow;
    private boolean isChecked;
    private Paint paint;
    private Paint paint2;

    private int drawIconType;
    private float iconProgress = 1.0f;

    private OnCheckedChangeListener onCheckedChangeListener;

    private int trackColorKey = Theme.key_fill_RedNormal;
    private int trackCheckedColorKey = Theme.key_switch2TrackChecked;
    private int thumbColorKey = Theme.key_windowBackgroundWhite;
    private int thumbCheckedColorKey = Theme.key_windowBackgroundWhite;

    private Drawable iconDrawable;
    private int lastIconColor;

    private boolean drawRipple;
    private RippleDrawable rippleDrawable;
    private Paint ripplePaint;
    private int[] pressedState = new int[]{android.R.attr.state_enabled, android.R.attr.state_pressed};
    private int colorSet;

    private boolean bitmapsCreated;
    private Bitmap[] overlayBitmap;
    private Canvas[] overlayCanvas;
    private Bitmap overlayMaskBitmap;
    private Canvas overlayMaskCanvas;
    private float overlayCx;
    private float overlayCy;
    private float overlayRad;
    private Paint overlayEraserPaint;
    private Paint overlayMaskPaint;

    private Theme.ResourcesProvider resourcesProvider;

    private int overrideColorProgress;

    private org.telegram.ui.Components.liquid.GlassSpring pressSpring;
    private org.telegram.ui.Components.liquid.SwitchLensRenderer lensRenderer;
    private float pressProgress;
    private float pressProgressAtDown;
    private boolean pressHeld;
    private long pressStartTime;
    private float dragTotalDx;
    private boolean pressDragging;
    private Bitmap lensBackdrop;
    private float lensBackdropLeft;
    private float lensBackdropTop;
    private float lensBackdropWidth;
    private float lensBackdropHeight;
    private boolean suppressDrawForCapture;
    private final Runnable unliftRunnable = () -> {
        if (!pressHeld && pressSpring != null) {
            pressSpring.animateTo(0f, 0.7f, 157.91367f);
        }
    };

    public interface OnCheckedChangeListener {
        void onCheckedChanged(Switch view, boolean isChecked);
    }

    public Switch(Context context) {
        this(context, null);
    }

    public Switch(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        rectF = new RectF();

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeCap(Paint.Cap.ROUND);
        paint2.setStrokeWidth(AndroidUtilities.dp(2));

        setHapticFeedbackEnabled(true);
        pressSpring = new org.telegram.ui.Components.liquid.GlassSpring(spring -> {
            pressProgress = Math.max(0f, Math.min(1f, spring.getValue()));
            if (pressProgress <= 0.01f && !pressHeld) {
                releaseLensBackdrop();
            }
            invalidate();
        });
    }

    public void beginGlasmioPress() {
        if (pressHeld) return;
        captureLensBackdrop();
        pressHeld = true;
        pressStartTime = SystemClock.uptimeMillis();
        dragTotalDx = 0f;
        pressDragging = false;
        pressProgressAtDown = progress;
        removeCallbacks(unliftRunnable);
        pressSpring.animateTo(1f, 0.625f, 541.54208f);
    }

    public void dragGlasmioPress(float dx) {
        if (!pressHeld) return;
        dragTotalDx += dx;
        if (Math.abs(dragTotalDx) > AndroidUtilities.dp(2.5f)) {
            pressDragging = true;
        }
        if (pressDragging) {
            final boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float delta = dragTotalDx / AndroidUtilities.dpf2(22f);
            progress = Math.max(0f, Math.min(1f, pressProgressAtDown + (rtl ? -delta : delta)));
            invalidate();
        }
    }

    public void endGlasmioPress() {
        if (!pressHeld) return;
        pressHeld = false;
        if (pressDragging) {
            boolean target = progress >= 0.5f;
            pressDragging = false;
            if (onCheckedChangeListener != null) {
                if (target != isChecked) {
                    isChecked = target;
                    onCheckedChangeListener.onCheckedChanged(this, target);
                }
                if (attachedToWindow) {
                    animateToCheckedState(target);
                } else {
                    setProgress(target ? 1f : 0f);
                }
            } else if (target != isChecked) {
                progress = pressProgressAtDown;
                invalidate();
            } else if (attachedToWindow) {
                animateToCheckedState(isChecked);
            } else {
                setProgress(isChecked ? 1f : 0f);
            }
        }
        scheduleGlasmioUnlift();
    }

    /** Ends a drag handled by RecyclerListView. If rollbackToChecked, the thumb springs back without changing state. */
    public void finishGlasmioDrag(boolean rollbackToChecked) {
        if (!pressHeld && !pressDragging) return;
        pressHeld = false;
        pressDragging = false;
        dragTotalDx = 0f;
        if (rollbackToChecked) {
            if (attachedToWindow) {
                animateToCheckedState(isChecked);
            } else {
                setProgress(isChecked ? 1f : 0f);
            }
        }
        scheduleGlasmioUnlift();
    }

    private void scheduleGlasmioUnlift() {
        long held = SystemClock.uptimeMillis() - pressStartTime;
        long delay = Math.max(0L, 220L - held);
        removeCallbacks(unliftRunnable);
        postDelayed(unliftRunnable, delay);
    }

    private void resetGlasmioPress() {
        removeCallbacks(unliftRunnable);
        pressHeld = false;
        pressDragging = false;
        dragTotalDx = 0f;
        pressProgress = 0f;
        if (pressSpring != null) {
            pressSpring.snapTo(0f);
        }
        releaseLensBackdrop();
        invalidate();
    }

    private void releaseLensBackdrop() {
        if (lensBackdrop != null) {
            lensBackdrop.recycle();
            lensBackdrop = null;
        }
    }

    private void captureLensBackdrop() {
        if (Build.VERSION.SDK_INT < 33) return;
        final int vw = getMeasuredWidth();
        final int vh = getMeasuredHeight();
        if (vw <= 0 || vh <= 0) return;
        final View root = getRootView();
        if (root == null || root.getWidth() <= 0 || root.getHeight() <= 0) return;
        View captureTarget = root;
        ViewParent parent = getParent();
        while (parent instanceof View) {
            if (parent instanceof RecyclerListView) {
                ViewParent listParent = parent.getParent();
                if (listParent instanceof View && ((View) listParent).getWidth() > 0 && ((View) listParent).getHeight() > 0) {
                    captureTarget = (View) listParent;
                }
                break;
            }
            parent = ((View) parent).getParent();
        }
        final float trackWidth = AndroidUtilities.dpf2(63f);
        final float trackHeight = AndroidUtilities.dpf2(28f);
        final float scale = Math.min(vw / trackWidth, vh / trackHeight);
        final float offsetX = (vw - trackWidth * scale) / 2f;
        final float offsetY = (vh - trackHeight * scale) / 2f;
        final float pad = AndroidUtilities.dpf2(72f);
        final int capW = Math.max(1, (int) Math.ceil((trackWidth + 2f * pad) * scale));
        final int capH = Math.max(1, (int) Math.ceil((trackHeight + 2f * pad) * scale));
        try {
            if (lensBackdrop == null || lensBackdrop.getWidth() != capW || lensBackdrop.getHeight() != capH) {
                releaseLensBackdrop();
                lensBackdrop = Bitmap.createBitmap(capW, capH, Bitmap.Config.ARGB_8888);
            }
            final int[] swLoc = new int[2];
            final int[] rootLoc = new int[2];
            getLocationInWindow(swLoc);
            captureTarget.getLocationInWindow(rootLoc);
            final float trackCenterX = offsetX + trackWidth * scale / 2f;
            final float trackCenterY = offsetY + trackHeight * scale / 2f;
            final int leftWindow = Math.round(swLoc[0] + trackCenterX - capW / 2f);
            final int topWindow = Math.round(swLoc[1] + trackCenterY - capH / 2f);

            Canvas bc = new Canvas(lensBackdrop);
            lensBackdrop.eraseColor(resolveCardColor());
            bc.save();
            bc.translate(rootLoc[0] - leftWindow, rootLoc[1] - topWindow);
            suppressDrawForCapture = true;
            try {
                captureTarget.draw(bc);
            } catch (Throwable ignored) {
            } finally {
                suppressDrawForCapture = false;
                bc.restore();
            }
            lensBackdropLeft = (leftWindow - swLoc[0] - offsetX) / scale;
            lensBackdropTop = (topWindow - swLoc[1] - offsetY) / scale;
            lensBackdropWidth = capW / scale;
            lensBackdropHeight = capH / scale;
        } catch (Throwable t) {
            releaseLensBackdrop();
        }
    }

    public void cancelGlasmioPress() {
        if (!pressHeld) return;
        pressHeld = false;
        if (pressDragging) {
            pressDragging = false;
            progress = pressProgressAtDown;
            invalidate();
        }
        removeCallbacks(unliftRunnable);
        postDelayed(unliftRunnable, 0L);
    }

    private int resolveCardColor() {
        ViewParent parent = getParent();
        while (parent instanceof android.view.View) {
            android.view.View v = (android.view.View) parent;
            Drawable bg = v.getBackground();
            if (bg instanceof ColorDrawable && Color.alpha(((ColorDrawable) bg).getColor()) == 255) {
                return ((ColorDrawable) bg).getColor();
            }
            parent = v.getParent();
        }
        return Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider);
    }

    private static int blendColors(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }

    @Keep
    public void setProgress(float value) {
        if (progress == value) {
            return;
        }
        progress = value;
        invalidate();
    }

    @Keep
    public float getProgress() {
        return progress;
    }

    @Keep
    public void setIconProgress(float value) {
        if (iconProgress == value) {
            return;
        }
        iconProgress = value;
        invalidate();
    }

    @Keep
    public float getIconProgress() {
        return iconProgress;
    }

    private void cancelCheckAnimator() {
        if (checkAnimator != null) {
            checkAnimator.cancel();
            checkAnimator = null;
        }
    }

    private void cancelIconAnimator() {
        if (iconAnimator != null) {
            iconAnimator.cancel();
            iconAnimator = null;
        }
    }

    public void setDrawIconType(int type) {
        drawIconType = type;
    }

    public void setDrawRipple(boolean value) {
        if (Build.VERSION.SDK_INT < 21 || value == drawRipple) {
            return;
        }
        drawRipple = value;

        if (rippleDrawable == null) {
            ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripplePaint.setColor(0xffffffff);
            Drawable maskDrawable;
            if (Build.VERSION.SDK_INT >= 23) {
                maskDrawable = null;
            } else {
                maskDrawable = new Drawable() {
                    @Override
                    public void draw(Canvas canvas) {
                        android.graphics.Rect bounds = getBounds();
                        canvas.drawCircle(bounds.centerX(), bounds.centerY(), AndroidUtilities.dp(18), ripplePaint);
                    }

                    @Override
                    public void setAlpha(int alpha) {

                    }

                    @Override
                    public void setColorFilter(ColorFilter colorFilter) {

                    }

                    @Override
                    public int getOpacity() {
                        return PixelFormat.UNKNOWN;
                    }
                };
            }
            ColorStateList colorStateList = new ColorStateList(
                new int[][]{StateSet.WILD_CARD},
                new int[]{0}
            );
            rippleDrawable = new BaseCell.RippleDrawableSafe(colorStateList, null, maskDrawable);
            if (Build.VERSION.SDK_INT >= 23) {
                rippleDrawable.setRadius(AndroidUtilities.dp(18));
            }
            rippleDrawable.setCallback(this);
        }
        if (isChecked && colorSet != 2 || !isChecked && colorSet != 1) {
            int color = Theme.getColor(isChecked ? Theme.key_switchTrackBlueSelectorChecked : Theme.key_switchTrackBlueSelector, resourcesProvider);
            color = processColor(color);
            ColorStateList colorStateList = new ColorStateList(
                new int[][]{StateSet.WILD_CARD},
                new int[]{color}
            );
            rippleDrawable.setColor(colorStateList);
            colorSet = isChecked ? 2 : 1;
        }
        if (Build.VERSION.SDK_INT >= 28 && value) {
            rippleDrawable.setHotspot(isChecked ? 0 : AndroidUtilities.dp(100), AndroidUtilities.dp(18));
        }
        rippleDrawable.setState(value ? pressedState : StateSet.NOTHING);
        invalidate();
    }

    @Override
    protected boolean verifyDrawable(Drawable who) {
        return super.verifyDrawable(who) || rippleDrawable != null && who == rippleDrawable;
    }

    protected int processColor(int color) {
        return color;
    }

    public void setColors(int track, int trackChecked, int thumb, int thumbChecked) {
        trackColorKey = track;
        trackCheckedColorKey = trackChecked;
        thumbColorKey = thumb;
        thumbCheckedColorKey = thumbChecked;
    }

    private void animateToCheckedState(boolean newCheckedState) {
        checkAnimator = ObjectAnimator.ofFloat(this, "progress", newCheckedState ? 1 : 0);
        checkAnimator.setDuration(200);
        checkAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                checkAnimator = null;
            }
        });
        checkAnimator.start();
    }

    private void animateIcon(boolean newCheckedState) {
        iconAnimator = ObjectAnimator.ofFloat(this, "iconProgress", newCheckedState ? 1 : 0);
        iconAnimator.setDuration(200);
        iconAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                iconAnimator = null;
            }
        });
        iconAnimator.start();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attachedToWindow = true;
        resetGlasmioPress();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        excludeSwitchFromSystemGesture();
    }

    private void excludeSwitchFromSystemGesture() {
        if (Build.VERSION.SDK_INT < 29 || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        java.util.ArrayList<android.graphics.Rect> rects = new java.util.ArrayList<>(1);
        rects.add(new android.graphics.Rect(0, 0, getWidth(), getHeight()));
        setSystemGestureExclusionRects(rects);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        attachedToWindow = false;
        resetGlasmioPress();
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        onCheckedChangeListener = listener;
    }

    public void setChecked(boolean checked, boolean animated) {
        setChecked(checked, drawIconType, animated);
    }

    public void setChecked(boolean checked, int iconType, boolean animated) {
        if (checked != isChecked) {
            isChecked = checked;
            if (attachedToWindow && animated) {
                animateToCheckedState(checked);
            } else {
                cancelCheckAnimator();
                setProgress(checked ? 1.0f : 0.0f);
            }
            if (onCheckedChangeListener != null) {
                onCheckedChangeListener.onCheckedChanged(this, checked);
            }
        }
        setDrawIconType(iconType, animated);
        if (!animated) {
            resetGlasmioPress();
        }
    }

    public void setIcon(int icon) {
        if (icon != 0) {
            iconDrawable = getResources().getDrawable(icon).mutate();
            if (iconDrawable != null) {
                iconDrawable.setColorFilter(new PorterDuffColorFilter(lastIconColor = Theme.getColor(isChecked ? trackCheckedColorKey : trackColorKey, resourcesProvider), PorterDuff.Mode.MULTIPLY));
            }
        } else {
            iconDrawable = null;
        }
        invalidate();
    }

    public void setDrawIconType(int iconType, boolean animated) {
        if (drawIconType != iconType) {
            drawIconType = iconType;
            if (attachedToWindow && animated) {
                animateIcon(iconType == 0);
            } else {
                cancelIconAnimator();
                setIconProgress(iconType == 0 ? 1.0f : 0.0f);
            }
        }
    }

    public boolean hasIcon() {
        return iconDrawable != null;
    }

    public boolean isChecked() {
        return isChecked;
    }

    public void setOverrideColor(int override) {
        if (overrideColorProgress == override) {
            return;
        }
        if (overlayBitmap == null) {
            try {
                overlayBitmap = new Bitmap[2];
                overlayCanvas = new Canvas[2];
                for (int a = 0; a < 2; a++) {
                    overlayBitmap[a] = Bitmap.createBitmap(getMeasuredWidth(), getMeasuredHeight(), Bitmap.Config.ARGB_8888);
                    overlayCanvas[a] = new Canvas(overlayBitmap[a]);
                }
                overlayMaskBitmap = Bitmap.createBitmap(getMeasuredWidth(), getMeasuredHeight(), Bitmap.Config.ARGB_8888);
                overlayMaskCanvas = new Canvas(overlayMaskBitmap);

                overlayEraserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                overlayEraserPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

                overlayMaskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                overlayMaskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
                bitmapsCreated = true;
            } catch (Throwable e) {
                return;
            }
        }
        if (!bitmapsCreated) {
            return;
        }
        overrideColorProgress = override;
        overlayCx = 0;
        overlayCy = 0;
        overlayRad = 0;
        invalidate();
    }

    public void setOverrideColorProgress(float cx, float cy, float rad) {
        overlayCx = cx;
        overlayCy = cy;
        overlayRad = rad;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (suppressDrawForCapture) {
            return;
        }
        if (getVisibility() != VISIBLE) {
            return;
        }

        final float trackWidth = AndroidUtilities.dpf2(63f);
        final float trackHeight = AndroidUtilities.dpf2(28f);
        final float scale = Math.min(getMeasuredWidth() / trackWidth, getMeasuredHeight() / trackHeight);
        final float offsetX = (getMeasuredWidth() - trackWidth * scale) / 2f;
        final float offsetY = (getMeasuredHeight() - trackHeight * scale) / 2f;
        final boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        final boolean isDark = resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark();
        final boolean glasmioPalette = (trackColorKey == Theme.key_switchTrack && trackCheckedColorKey == Theme.key_switchTrackChecked)
                || (trackColorKey == Theme.key_switchTrackBlue && trackCheckedColorKey == Theme.key_switchTrackBlueChecked);


        int color1;
        int color2;
        float colorProgress;
        int r1;
        int r2;
        int g1;
        int g2;
        int b1;
        int b2;
        int a1;
        int a2;
        int red;
        int green;
        int blue;
        int alpha;
        int color;

        for (int a = 0; a < 2; a++) {
            if (a == 1 && overrideColorProgress == 0) {
                continue;
            }
            Canvas canvasToDraw = a == 0 ? canvas : overlayCanvas[0];

            if (a == 1) {
                overlayBitmap[0].eraseColor(0);
                paint.setColor(0xff000000);
                overlayMaskCanvas.drawRect(0, 0, overlayMaskBitmap.getWidth(), overlayMaskBitmap.getHeight(), paint);
                overlayMaskCanvas.drawCircle(overlayCx - getX(), overlayCy - getY(), overlayRad, overlayEraserPaint);
            }
            if (overrideColorProgress == 1) {
                colorProgress = a == 0 ? 0 : 1;
            } else if (overrideColorProgress == 2) {
                colorProgress = a == 0 ? 1 : 0;
            } else {
                colorProgress = progress;
            }

            if (glasmioPalette) {
                color1 = isDark ? 0xFF59595E : 0xFFC5C5C7;
                color2 = isDark ? 0xFF30D158 : 0xFF34C759;
            } else {
                color1 = processColor(Theme.getColor(trackColorKey, resourcesProvider));
                color2 = processColor(Theme.getColor(trackCheckedColorKey, resourcesProvider));
            }
            if (a == 0 && iconDrawable != null && lastIconColor != (isChecked ? color2 : color1)) {
                iconDrawable.setColorFilter(new PorterDuffColorFilter(lastIconColor = (isChecked ? color2 : color1), PorterDuff.Mode.MULTIPLY));
            }

            r1 = Color.red(color1);
            r2 = Color.red(color2);
            g1 = Color.green(color1);
            g2 = Color.green(color2);
            b1 = Color.blue(color1);
            b2 = Color.blue(color2);
            a1 = Color.alpha(color1);
            a2 = Color.alpha(color2);

            red = (int) (r1 + (r2 - r1) * colorProgress);
            green = (int) (g1 + (g2 - g1) * colorProgress);
            blue = (int) (b1 + (b2 - b1) * colorProgress);
            alpha = (int) (a1 + (a2 - a1) * colorProgress);
            color = ((alpha & 0xff) << 24) | ((red & 0xff) << 16) | ((green & 0xff) << 8) | (blue & 0xff);
            paint.setColor(color);
            paint2.setColor(color);

            canvasToDraw.save();
            canvasToDraw.translate(offsetX, offsetY);
            canvasToDraw.scale(scale, scale);
            rectF.set(0, 0, trackWidth, trackHeight);
            canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(14f), AndroidUtilities.dpf2(14f), paint);

            int rippleTx = Math.round(AndroidUtilities.dpf2(2f + 18.5f + 22f * (rtl ? 1f - progress : progress)));
            int rippleTy = Math.round(AndroidUtilities.dpf2(14f));
            if (a == 0 && rippleDrawable != null) {
                rippleDrawable.setBounds(rippleTx - AndroidUtilities.dp(18), rippleTy - AndroidUtilities.dp(18), rippleTx + AndroidUtilities.dp(18), rippleTy + AndroidUtilities.dp(18));
                rippleDrawable.draw(canvasToDraw);
            }
            canvasToDraw.restore();
            if (a == 1) {
                canvasToDraw.drawBitmap(overlayMaskBitmap, 0, 0, overlayMaskPaint);
            }
        }
        if (overrideColorProgress != 0) {
            canvas.drawBitmap(overlayBitmap[0], 0, 0, null);
        }

        for (int a = 0; a < 2; a++) {
            if (a == 1 && overrideColorProgress == 0) {
                continue;
            }
            Canvas canvasToDraw = a == 0 ? canvas : overlayCanvas[1];

            if (a == 1) {
                overlayBitmap[1].eraseColor(0);
            }
            if (overrideColorProgress == 1) {
                colorProgress = a == 0 ? 0 : 1;
            } else if (overrideColorProgress == 2) {
                colorProgress = a == 0 ? 1 : 0;
            } else {
                colorProgress = progress;
            }

            if (glasmioPalette) {
                color1 = 0xFFFFFFFF;
                color2 = 0xFFFFFFFF;
            } else {
                color1 = Theme.getColor(thumbColorKey, resourcesProvider);
                color2 = processColor(Theme.getColor(thumbCheckedColorKey, resourcesProvider));
            }
            r1 = Color.red(color1);
            r2 = Color.red(color2);
            g1 = Color.green(color1);
            g2 = Color.green(color2);
            b1 = Color.blue(color1);
            b2 = Color.blue(color2);
            a1 = Color.alpha(color1);
            a2 = Color.alpha(color2);

            red = (int) (r1 + (r2 - r1) * colorProgress);
            green = (int) (g1 + (g2 - g1) * colorProgress);
            blue = (int) (b1 + (b2 - b1) * colorProgress);
            alpha = (int) (a1 + (a2 - a1) * colorProgress);
            paint.setColor(((alpha & 0xff) << 24) | ((red & 0xff) << 16) | ((green & 0xff) << 8) | (blue & 0xff));

            final float thumbProgress = rtl ? 1f - progress : progress;
            final float restingLeft = AndroidUtilities.dpf2(2f) + AndroidUtilities.dpf2(22f) * thumbProgress;
            final float restingTop = AndroidUtilities.dpf2(2f);
            final float restingWidth = AndroidUtilities.dpf2(37f);
            final float restingHeight = AndroidUtilities.dpf2(24f);
            final float press = a == 0 ? Math.max(0f, Math.min(1f, pressProgress)) : 0f;
            final float centerX = restingLeft + restingWidth / 2f;
            final float centerY = restingTop + restingHeight / 2f;
            final float thumbWidth = restingWidth + (AndroidUtilities.dpf2(58f) - restingWidth) * press;
            final float thumbHeight = restingHeight + (AndroidUtilities.dpf2(38.333333f) - restingHeight) * press;
            final float thumbLeft = centerX - thumbWidth / 2f;
            final float thumbTop = centerY - thumbHeight / 2f;
            canvasToDraw.save();
            canvasToDraw.translate(offsetX, offsetY);
            canvasToDraw.scale(scale, scale);
            if (a == 0) {
                if (press > 0.001f) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        if (lensRenderer == null) {
                            lensRenderer = new org.telegram.ui.Components.liquid.SwitchLensRenderer();
                        }
                        int baseTrack = glasmioPalette
                                ? (isDark ? 0xFF59595E : 0xFFC5C5C7)
                                : processColor(Theme.getColor(trackColorKey, resourcesProvider));
                        int onTrack = glasmioPalette
                                ? (isDark ? 0xFF30D158 : 0xFF34C759)
                                : processColor(Theme.getColor(trackCheckedColorKey, resourcesProvider));
                        int trackNow = blendColors(baseTrack, onTrack, progress);
                        lensRenderer.draw(canvasToDraw, centerX, centerY, thumbWidth, thumbHeight,
                                AndroidUtilities.dpf2(0f), AndroidUtilities.dpf2(0f),
                                AndroidUtilities.dpf2(63f), AndroidUtilities.dpf2(28f),
                                resolveCardColor(), trackNow, onTrack, press, isDark,
                                lensBackdrop, lensBackdropLeft, lensBackdropTop, lensBackdropWidth, lensBackdropHeight);
                    } else {
                        int shadowAlpha = Math.round(42f * press);
                        paint.setColor(Color.argb(shadowAlpha, 0, 0, 0));
                        canvasToDraw.drawRoundRect(thumbLeft + AndroidUtilities.dpf2(1f), thumbTop + AndroidUtilities.dpf2(2.4f),
                                thumbLeft + thumbWidth - AndroidUtilities.dpf2(1f), thumbTop + thumbHeight + AndroidUtilities.dpf2(2.4f),
                                thumbHeight / 2f, thumbHeight / 2f, paint);
                        paint.setColor(0xFFFFFFFF);
                        paint.setAlpha(Math.round(255 * press));
                        canvasToDraw.drawRoundRect(thumbLeft, thumbTop, thumbLeft + thumbWidth, thumbTop + thumbHeight,
                                thumbHeight / 2f, thumbHeight / 2f, paint);
                        paint.setAlpha(255);
                    }
                }
                if (press < 0.999f) {
                    int white = 0xFFFFFFFF;
                    int white2 = glasmioPalette ? white : blendColors(thumbColorKey != 0 ? Theme.getColor(thumbColorKey, resourcesProvider) : white, white, colorProgress);
                    paint.setColor(white2);
                    paint.setAlpha(Math.round(255 * (1f - press)));
                    canvasToDraw.drawRoundRect(thumbLeft, thumbTop, thumbLeft + thumbWidth, thumbTop + thumbHeight,
                            thumbHeight / 2f, thumbHeight / 2f, paint);
                    paint.setAlpha(255);
                }
            } else {
                rectF.set(restingLeft, restingTop, restingLeft + restingWidth, restingTop + restingHeight);
                canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(12f), AndroidUtilities.dpf2(12f), paint);
            }

            int tx = Math.round(centerX);
            int ty = Math.round(centerY);
            if (a == 0) {
                if (iconDrawable != null) {
                    iconDrawable.setBounds(tx - iconDrawable.getIntrinsicWidth() / 2, ty - iconDrawable.getIntrinsicHeight() / 2, tx + iconDrawable.getIntrinsicWidth() / 2, ty + iconDrawable.getIntrinsicHeight() / 2);
                    iconDrawable.draw(canvasToDraw);
                } else if (drawIconType == 1) {
                    tx -= AndroidUtilities.dp(10.8f) - AndroidUtilities.dp(1.3f) * progress;
                    ty -= AndroidUtilities.dp(8.5f) - AndroidUtilities.dp(0.5f) * progress;
                    int startX2 = (int) AndroidUtilities.dpf2(4.6f) + tx;
                    int startY2 = (int) (AndroidUtilities.dpf2(9.5f) + ty);
                    int endX2 = startX2 + AndroidUtilities.dp(2);
                    int endY2 = startY2 + AndroidUtilities.dp(2);

                    int startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
                    int startY = (int) AndroidUtilities.dpf2(5.4f) + ty;
                    int endX = startX + AndroidUtilities.dp(7);
                    int endY = startY + AndroidUtilities.dp(7);

                    startX = (int) (startX + (startX2 - startX) * progress);
                    startY = (int) (startY + (startY2 - startY) * progress);
                    endX = (int) (endX + (endX2 - endX) * progress);
                    endY = (int) (endY + (endY2 - endY) * progress);
                    canvasToDraw.drawLine(startX, startY, endX, endY, paint2);

                    startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
                    startY = (int) AndroidUtilities.dpf2(12.5f) + ty;
                    endX = startX + AndroidUtilities.dp(7);
                    endY = startY - AndroidUtilities.dp(7);
                    canvasToDraw.drawLine(startX, startY, endX, endY, paint2);
                } else if (drawIconType == 2 || iconAnimator != null) {
                    paint2.setAlpha((int) (255 * (1.0f - iconProgress)));
                    canvasToDraw.drawLine(tx, ty, tx, ty - AndroidUtilities.dp(5), paint2);
                    canvasToDraw.save();
                    canvasToDraw.rotate(-90 * iconProgress, tx, ty);
                    canvasToDraw.drawLine(tx, ty, tx + AndroidUtilities.dp(4), ty, paint2);
                    canvasToDraw.restore();
                }
            }
            canvasToDraw.restore();
            if (a == 1) {
                canvasToDraw.drawBitmap(overlayMaskBitmap, 0, 0, overlayMaskPaint);
            }
        }
        if (overrideColorProgress != 0) {
            canvas.drawBitmap(overlayBitmap[1], 0, 0, null);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(isChecked);
        //info.setContentDescription(isChecked ? LocaleController.getString(R.string.NotificationsOn) : LocaleController.getString(R.string.NotificationsOff));
    }
}
