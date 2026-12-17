package com.podsetnik;

import android.content.Context;
import android.content.Intent;
import android.speech.RecognizerIntent;

import java.util.ArrayList;
import java.util.Locale;

/** Pretvaranje govora u tekst (srpski), uz prebacivanje ćirilice u latinicu. */
public final class VoiceInput {
    private VoiceInput() {
    }

    public static final class Result {
        public final String text;
        public final boolean important;

        Result(String text, boolean important) {
            this.text = text;
            this.important = important;
        }
    }

    public static Intent recognizerIntent(Context c) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "sr-RS");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "sr-RS");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, c.getString(R.string.voice_prompt));
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        return i;
    }

    /** Ako rečenica počne sa "važno" ili "hitno", zadatak dobija crvenu zastavicu. */
    public static Result parse(Intent data) {
        if (data == null) return null;
        ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (r == null || r.isEmpty() || r.get(0) == null) return null;
        String s = toLatin(r.get(0)).trim();
        boolean important = false;
        String lower = s.toLowerCase(Locale.ROOT);
        for (String kw : new String[]{"važno", "vazno", "hitno"}) {
            if (lower.startsWith(kw)
                    && (lower.length() == kw.length() || !Character.isLetter(lower.charAt(kw.length())))) {
                important = true;
                s = s.substring(kw.length()).replaceFirst("^[\\s,.:;!\\-]+", "");
                break;
            }
        }
        if (s.isEmpty()) return null;
        s = Character.toUpperCase(s.charAt(0)) + s.substring(1);
        return new Result(s, important);
    }

    private static final String CYR = "абвгдђежзијклљмнњопрстћуфхцчџш";
    private static final String[] LAT = {
            "a", "b", "v", "g", "d", "đ", "e", "ž", "z", "i", "j", "k", "l", "lj", "m",
            "n", "nj", "o", "p", "r", "s", "t", "ć", "u", "f", "h", "c", "č", "dž", "š"
    };

    public static String toLatin(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            char lower = Character.toLowerCase(ch);
            int idx = CYR.indexOf(lower);
            if (idx < 0) {
                sb.append(ch);
                continue;
            }
            String lat = LAT[idx];
            if (ch != lower) {
                lat = Character.toUpperCase(lat.charAt(0)) + lat.substring(1);
            }
            sb.append(lat);
        }
        return sb.toString();
    }
}
