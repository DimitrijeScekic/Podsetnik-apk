package com.podsetnik;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Ikonica "Glasovni unos" na ekranu telefona: odmah pokreće snimanje,
 * pretvara govor u tekst i dodaje novi red u listu (i widget).
 */
public class VoiceActivity extends Activity {
    private static final int REQ_SPEECH = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState == null) {
            try {
                startActivityForResult(VoiceInput.recognizerIntent(this), REQ_SPEECH);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.voice_not_available, Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK) {
            VoiceInput.Result r = VoiceInput.parse(data);
            if (r != null) {
                TaskStore.get(this).add(r.text, r.important);
                Toast.makeText(this, getString(R.string.voice_added, r.text), Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
