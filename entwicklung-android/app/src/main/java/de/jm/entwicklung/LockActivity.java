package de.jm.entwicklung;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

/**
 * Zweiter Faktor: Bevor die App öffnet, muss Fingerabdruck/Gesicht oder die Handy-PIN bestätigt werden.
 * Erster Faktor ist die Google-Anmeldung (mit Googles 2-Schritt-Bestätigung) im Chrome-Fenster.
 */
public abstract class LockActivity extends FragmentActivity {

    static final String BASE = "https://script.google.com/macros/s/AKfycby_KIF-yY3uqglnjq0boasGVTx9gp3td-_rE7HuWiM99ZHNgxTNlPFXBfcg-DQId5-L/exec";

    protected abstract String appKey();
    protected boolean needBio() { return true; }

    private volatile boolean updateDa = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        android.content.SharedPreferences sp = getSharedPreferences("upd", MODE_PRIVATE);
        if (System.currentTimeMillis() - sp.getLong("last", 0) > 6 * 3600_000L) {
            new Thread(() -> { int rv = UpdateActivity.remoteVersion(); if (rv > 0) sp.edit().putLong("last", System.currentTimeMillis()).apply(); updateDa = rv > BuildConfig.VERSION_CODE; }).start();
        }
        if (!needBio()) { open(); return; }
        int auth = BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        if (BiometricManager.from(this).canAuthenticate(auth) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Bitte zuerst eine Bildschirmsperre (PIN oder Fingerabdruck) einrichten.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult r) { open(); }

                    @Override
                    public void onAuthenticationError(int code, @NonNull CharSequence msg) { finish(); }
                });
        prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle(String.valueOf(getTitle()))
                .setSubtitle("Zum Öffnen bestätigen")
                .setAllowedAuthenticators(auth)
                .build());
    }

    private void open() {
        if (updateDa) {
            new android.app.AlertDialog.Builder(this).setTitle("Update verfügbar")
                .setMessage("Eine neue Version ist da. Jetzt installieren? Deine Daten bleiben erhalten.")
                .setPositiveButton("Installieren", (d, w) -> { startActivity(new android.content.Intent(this, UpdateActivity.class)); finish(); })
                .setNegativeButton("Später", (d, w) -> { updateDa = false; open(); })
                .setCancelable(false).show();
            return;
        }
        CustomTabsIntent tab = new CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(new CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF12141A).build())
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build();
        String k = appKey();
        tab.launchUrl(this, Uri.parse(k.startsWith("https://") ? k : BASE + "?app=" + k));
        finish();
    }
}
