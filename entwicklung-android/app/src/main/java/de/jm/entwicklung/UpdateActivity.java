package de.jm.entwicklung;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** Lädt die neueste Entwicklung-APK von GitHub. Installieren über die alte Version – Daten bleiben erhalten. */
public class UpdateActivity extends Activity {
    static final String APK = "https://github.com/jaouhermse/JIY/releases/download/entwicklung-apk/Entwicklung.apk";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Toast.makeText(this, "Neueste Version wird geladen – danach antippen und installieren", Toast.LENGTH_LONG).show();
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(APK))); } catch (Exception e) { }
        finish();
    }
}
