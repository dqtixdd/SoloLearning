package com.softwareedu.mobile.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SystemPanel extends LinearLayout {
    public SystemPanel(Context context, String title) {
        super(context);
        setOrientation(VERTICAL);
        int pad = SystemTheme.dp(context, 16);
        setPadding(pad, pad, pad, pad);
        setMinimumHeight(SystemTheme.dp(context, 56));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(SystemTheme.PANEL);
        bg.setCornerRadius(SystemTheme.dp(context, 18));
        bg.setStroke(SystemTheme.dp(context, 1.2f), SystemTheme.CYAN);
        setBackground(bg);
        setElevation(SystemTheme.dp(context, 5));
        if (title != null && !title.isEmpty()) addView(label(context, title, 14, SystemTheme.CYAN, true));
    }

    public TextView addText(String text, int sp, int color, boolean bold) {
        TextView view = label(getContext(), text, sp, color, bold);
        addView(view);
        return view;
    }

    public static TextView label(Context context, String text, int sp, int color, boolean bold) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextColor(color);
        label.setTextSize(sp);
        label.setLineSpacing(0, 1.18f);
        label.setIncludeFontPadding(true);
        if (bold) label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SystemTheme.dp(context, 8);
        label.setLayoutParams(lp);
        return label;
    }
}
