package com.softwareedu.mobile.ui;

import android.graphics.Color;

public final class SystemTheme {
    private SystemTheme() {}

    public static final int BG = Color.rgb(5, 11, 24);
    public static final int BG_DEEP = Color.rgb(2, 5, 13);
    public static final int CYAN = Color.rgb(67, 231, 255);
    public static final int CYAN_SOFT = Color.rgb(32, 170, 220);
    public static final int PANEL = Color.argb(218, 9, 24, 45);
    public static final int PANEL_DARK = Color.argb(238, 6, 16, 32);
    public static final int TEXT = Color.rgb(225, 247, 255);
    public static final int TEXT_MUTED = Color.rgb(137, 174, 195);
    public static final int GOLD = Color.rgb(255, 207, 92);
    public static final int GREEN = Color.rgb(75, 236, 161);
    public static final int DANGER_SOFT = Color.rgb(255, 112, 128);

    public static int dp(android.content.Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
