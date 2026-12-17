package com.podsetnik;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/** Podešavanja izgleda: boja, providnost, nijanse redova. */
public final class Appearance {
    public static final int[] COLORS = {
            0xFF000000, // crna
            0xFF1E2027, // tamnosiva
            0xFF0E2A4A, // teget
            0xFF0F3A2A, // tamnozelena
            0xFF33204F, // ljubičasta
            0xFF4E1424, // bordo
            0xFF3E2C1C, // braon
            0xFF1F3A44  // petrolej
    };

    private static final String KEY_COLOR = "ap_color";
    private static final String KEY_OPACITY = "ap_opacity";
    private static final String KEY_ALT = "ap_alt_rows";
    private static final String KEY_CONTRAST = "ap_contrast";
    private static final String KEY_TEXT = "ap_text_size";

    public static final int TEXT_MIN = 11;
    public static final int TEXT_MAX = 26;

    /** Veličina teksta zadatka u sp. */
    public static int textSize(Context c) {
        return p(c).getInt(KEY_TEXT, 16);
    }

    public static void setTextSize(Context c, int sp) {
        p(c).edit().putInt(KEY_TEXT, Math.max(TEXT_MIN, Math.min(TEXT_MAX, sp))).commit();
    }

    /** Vertikalni razmak u redu (dp), srazmeran veličini teksta. */
    public static int rowPaddingDp(Context c) {
        return Math.max(3, Math.round(textSize(c) * 0.45f));
    }

    private Appearance() {
    }

    private static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences(TaskStore.PREFS, Context.MODE_PRIVATE);
    }

    public static int baseColor(Context c) {
        return p(c).getInt(KEY_COLOR, COLORS[1]);
    }

    /** 0..100 % neprovidnosti pozadine. */
    public static int opacity(Context c) {
        return p(c).getInt(KEY_OPACITY, 80);
    }

    public static boolean altRows(Context c) {
        return p(c).getBoolean(KEY_ALT, true);
    }

    /** 0..100 razlika između nijansi redova. */
    public static int contrast(Context c) {
        return p(c).getInt(KEY_CONTRAST, 40);
    }

    public static void setBaseColor(Context c, int v) {
        p(c).edit().putInt(KEY_COLOR, v).commit();
    }

    public static void setOpacity(Context c, int v) {
        p(c).edit().putInt(KEY_OPACITY, v).commit();
    }

    public static void setAltRows(Context c, boolean v) {
        p(c).edit().putBoolean(KEY_ALT, v).commit();
    }

    public static void setContrast(Context c, int v) {
        p(c).edit().putInt(KEY_CONTRAST, v).commit();
    }

    /** Alfa (0..255) pozadine widgeta. */
    public static int bgAlpha(Context c) {
        return Math.round(opacity(c) * 255f / 100f);
    }

    /** Boja pozadine sa primenjenom providnošću. */
    public static int bgColorWithAlpha(Context c, int minOpacity) {
        int op = Math.max(opacity(c), minOpacity);
        int base = baseColor(c);
        return Color.argb(Math.round(op * 255f / 100f), Color.red(base), Color.green(base), Color.blue(base));
    }

    /**
     * Pozadina reda: svaki drugi red dobija svetliju nijansu iste boje
     * (prozirni beli sloj preko osnovne boje).
     */
    public static int rowColor(Context c, int position) {
        if (!altRows(c) || position % 2 == 0) return Color.TRANSPARENT;
        int a = Math.round(contrast(c) / 100f * 70f);
        return Color.argb(a, 255, 255, 255);
    }
}
