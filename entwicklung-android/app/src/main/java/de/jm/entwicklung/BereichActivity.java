package de.jm.entwicklung;

/** Mein Bereich: öffnet die gemeinsame Startseite. Dort entsperrt Fingerabdruck/PIN (WebAuthn), deshalb hier keine zweite Abfrage. */
public class BereichActivity extends LockActivity {
    @Override protected String appKey() { return "https://jaouhermse.github.io/apps/"; }
    @Override protected boolean needBio() { return false; }
}
