package de.jm.entwicklung;

/** Kunden: die Seite selbst verlangt den Login von „Mein Bereich“. */
public class KundenActivity extends LockActivity {
    @Override protected String appKey() { return "https://jaouhermse.github.io/apps/kunden/"; }
    @Override protected boolean needBio() { return false; }
}
