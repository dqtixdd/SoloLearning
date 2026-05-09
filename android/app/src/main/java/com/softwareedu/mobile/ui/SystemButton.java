package com.softwareedu.mobile.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.MotionEvent;
import android.widget.TextView;

/**
 * Reusable mobile action control.
 *
 * This deliberately uses Android's built-in RippleDrawable/state-list touch system instead of a
 * flat TextView background, so every tap has visible feedback: ripple, brighter glow stroke,
 * elevation, and a tiny press scale. It stays dependency-light while behaving like a real mobile
 * button.
 */
public class SystemButton extends TextView {
    public enum Variant { PRIMARY, SECONDARY, DANGER }

    private final float normalElevation;
    private final float pressedElevation;

    public SystemButton(Context context, String text, Variant variant) {
        super(context);
        setText(text);
        setGravity(android.view.Gravity.CENTER);
        setTextSize(15);
        setTypeface(Typeface.DEFAULT_BOLD);
        setMinHeight(SystemTheme.dp(context, 52));
        int padX = SystemTheme.dp(context, 18);
        setPadding(padX, 0, padX, 0);
        setBackground(buildBackground(context, variant));
        setTextColor(variant == Variant.SECONDARY ? SystemTheme.TEXT : 0xFF03101B);
        setClickable(true);
        setFocusable(true);
        normalElevation = SystemTheme.dp(context, 4);
        pressedElevation = SystemTheme.dp(context, 12);
        setElevation(normalElevation);
        setStateListAnimator(null);
        setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.975f).scaleY(0.975f).translationY(SystemTheme.dp(context, 1)).setDuration(70).start();
                view.setElevation(pressedElevation);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).translationY(0).setDuration(120).start();
                view.setElevation(normalElevation);
            }
            return false;
        });
    }

    private RippleDrawable buildBackground(Context context, Variant variant) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, shape(context, variant, true));
        states.addState(new int[]{android.R.attr.state_focused}, shape(context, variant, true));
        states.addState(new int[]{}, shape(context, variant, false));
        int ripple = variant == Variant.DANGER ? 0x77FFFFAA : 0x9943E7FF;
        return new RippleDrawable(ColorStateList.valueOf(ripple), states, mask(context));
    }

    private GradientDrawable shape(Context context, Variant variant, boolean active) {
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors(variant, active));
        bg.setCornerRadius(SystemTheme.dp(context, 16));
        int stroke = active ? SystemTheme.dp(context, 3) : SystemTheme.dp(context, 1);
        int strokeColor = variant == Variant.DANGER ? 0xFFFFFFAA : active ? 0xFFFFFFFF : SystemTheme.CYAN;
        bg.setStroke(stroke, strokeColor);
        return bg;
    }

    private GradientDrawable mask(Context context) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(SystemTheme.dp(context, 16));
        return mask;
    }

    private int[] colors(Variant variant, boolean active) {
        if (variant == Variant.SECONDARY) return active ? new int[]{0x5543E7FF, 0xAA43E7FF} : new int[]{0x22000000, 0x3343E7FF};
        if (variant == Variant.DANGER) return active ? new int[]{0xFFFF99A8, 0xFFFFFF99} : new int[]{0xFFFF7080, 0xFFFFCF5C};
        return active ? new int[]{0xFFFFFFFF, 0xFF7EFFFF} : new int[]{SystemTheme.CYAN, 0xFF7EEBFF};
    }
}
