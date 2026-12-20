package de.jm.entwicklung;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Lädt die neue Version im Hintergrund und installiert sie mit einem Tipp (Android fragt einmal nach Bestätigung). */
public class UpdateActivity extends Activity {
    static final String REL = "https://github.com/jaouhermse/JIY/releases/download/entwicklung-apk/";
    private TextView txt; private ProgressBar bar; private Button btn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(56, 56, 56, 56); l.setGravity(Gravity.CENTER_HORIZONTAL);
        txt = new TextView(this); txt.setTextSize(17); txt.setText("Suche nach Update …");
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.setMax(100);
        btn = new Button(this); btn.setText("Schließen"); btn.setOnClickListener(v -> finish());
        l.addView(txt); l.addView(bar); l.addView(btn); setContentView(l); setTitle("App aktualisieren");
        if ("de.jm.entwicklung.DONE".equals(getIntent().getAction())) { handleStatus(getIntent()); return; }
        start();
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); if ("de.jm.entwicklung.DONE".equals(i.getAction())) handleStatus(i); }

    static int remoteVersion() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(REL + "version.txt").openConnection();
            c.setConnectTimeout(5000); c.setReadTimeout(5000); c.setInstanceFollowRedirects(true);
            if (c.getResponseCode() != 200) return -1;
            try (InputStream in = c.getInputStream()) { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] bf = new byte[256]; int n; while ((n = in.read(bf)) > 0) bo.write(bf, 0, n); return Integer.parseInt(bo.toString("UTF-8").trim()); }
        } catch (Exception e) { return -1; }
    }

    private void ui(String t, int p) { runOnUiThread(() -> { txt.setText(t); if (p >= 0) bar.setProgress(p); }); }

    private void start() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            txt.setText("Einmalig nötig: Erlaube „Entwicklung“, Updates zu installieren. Danach zurück und erneut „Update“ wählen.");
            btn.setText("Einstellung öffnen");
            btn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))));
            return;
        }
        new Thread(() -> {
            int rv = remoteVersion();
            if (rv < 0) { ui("Update-Server nicht erreichbar – Internet prüfen.", -1); return; }
            if (rv <= BuildConfig.VERSION_CODE) { ui("Du hast schon die neueste Version (1.0." + BuildConfig.VERSION_CODE + ").", 100); return; }
            try {
                ui("Lade Version 1.0." + rv + " …", 0);
                File f = new File(getCacheDir(), "update.apk");
                HttpURLConnection c = (HttpURLConnection) new URL(REL + "Entwicklung.apk").openConnection();
                c.setInstanceFollowRedirects(true);
                long len = c.getContentLengthLong(), got = 0;
                try (InputStream in = c.getInputStream(); OutputStream o = new FileOutputStream(f)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) > 0) { o.write(buf, 0, n); got += n; if (len > 0) ui("Lade Version 1.0." + rv + " …", (int) (got * 100 / len)); }
                }
                ui("Installiere …", 100);
                PackageInstaller pi = getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                int id = pi.createSession(sp);
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (OutputStream o = s.openWrite("app", 0, f.length()); InputStream in = new FileInputStream(f)) {
                        byte[] buf = new byte[65536]; int n; while ((n = in.read(buf)) > 0) o.write(buf, 0, n); s.fsync(o);
                    }
                    Intent done = new Intent(this, UpdateActivity.class).setAction("de.jm.entwicklung.DONE");
                    PendingIntent pend = PendingIntent.getActivity(this, 1, done, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                    s.commit(pend.getIntentSender());
                }
            } catch (Exception e) { ui("Update fehlgeschlagen: " + e.getMessage(), -1); }
        }).start();
    }

    private void handleStatus(Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -99);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) startActivity(confirm);
            txt.setText("Bitte „Aktualisieren“ bestätigen.");
        } else if (st == PackageInstaller.STATUS_SUCCESS) {
            txt.setText("Fertig – neue Version installiert ✓");
        } else if (st != -99) {
            txt.setText("Installation abgebrochen oder fehlgeschlagen.");
        }
    }
}
