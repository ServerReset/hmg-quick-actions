package com.adiprehets.quickchargeport;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Map;

import hmgapi.client.HmgApi;

/**
 * One press, one decision, and it says which way it went and why.
 *
 * The car reports no charge-door state, so the toggle remembers what it last sent.
 * A charging car is a free, reliable exception: if it's charging, the door is open.
 * Nothing is ever sent unless the car is in P.
 */
public final class Toggle extends Activity {

    private static final String PREF = "quick-chargeport";
    private static final String LAST = "last";              // "open" or "close"
    private static final String LAST_AT = "last_at";
    private static final long MEMORY_MS = 24 * 60 * 60 * 1000L;
    private static final int CALL_TIMEOUT_MS = 20000;

    /** a second press while the first is still talking to HMG-API: one command, not two */
    private static volatile boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (busy) {
            say("Charge port: still working\nGive it a moment, then press again.");
            return;
        }
        busy = true;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try { act(); } finally { busy = false; }
            }
        }, "quick-chargeport");
        t.setDaemon(true);
        t.start();
    }

    private void act() {
        try {
            HmgApi api = HmgApi.connect().timeout(CALL_TIMEOUT_MS);
            if (!api.available()) {
                say("Charge port: nothing sent\nHMG-API isn't running, so the car wasn't asked.");
                return;
            }

            boolean charging = false;
            boolean parkKnown = false, parked = false;
            try {
                Map<String, String> v = api.vehicle("charging", "gear.park");
                if (v != null) {
                    charging = truthy(v.get("charging"));
                    String park = v.get("gear.park");
                    parkKnown = park != null && park.length() > 0
                            && !"unknown".equalsIgnoreCase(park) && !"-1".equals(park);
                    parked = truthy(park);
                }
            } catch (Exception ignored) {
                // no reading: the remembered state below still works
            }

            // The door only moves when parked. Refuse here so nothing is sent at all,
            // and say why — the car's own refusal would say the same thing less clearly.
            if (parkKnown && !parked) {
                say("Charge port: not moved\nThe car isn't in P.\nThe door only opens or closes when parked.");
                return;
            }

            SharedPreferences p = pref();
            String last = p.getString(LAST, null);
            boolean remembered = last != null
                    && System.currentTimeMillis() - p.getLong(LAST_AT, 0L) < MEMORY_MS;

            boolean close;
            String because;
            if (charging) {
                close = true;
                because = "The car is charging, so the door is open.";
            } else if (remembered) {
                close = "open".equals(last);
                because = "Last action: " + ("open".equals(last) ? "opened by this button." : "closed by this button.");
            } else {
                close = false;
                because = "Nothing known about the door — trying to open.";
            }

            String action = close ? "close" : "open";
            String r = api.command("charge_door", action);
            if (r != null && r.startsWith("ok")) {
                p.edit().putString(LAST, action).putLong(LAST_AT, System.currentTimeMillis()).apply();
                say("Charge port: " + (close ? "CLOSING" : "OPENING") + "\n" + because);
                return;
            }

            String s = r == null ? "no answer from the car"
                    : r.startsWith("refused:") ? r.substring(8).trim() : r;
            String plain;
            if (s.indexOf("isn't in P") >= 0)
                plain = "The car isn't in P.\nThe door only opens or closes when parked.";
            else if (s.indexOf("once every 5 s") >= 0)
                plain = "Wait 5 seconds between port commands.";
            else if (s.indexOf("waiting for the owner") >= 0)
                plain = "HMG-API is asking on screen whether this may use car commands — answer it, then press again.";
            else plain = s + (s.endsWith(".") ? "" : ".");
            say("Charge port: not moved\n" + plain);
        } catch (Throwable x) {
            say("Charge port: nothing sent\nCan't reach HMG-API: " + shorten(x));
        }
    }

    private SharedPreferences pref() { return getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    private static boolean truthy(String v) {
        if (v == null) return false;
        return "1".equals(v) || "true".equalsIgnoreCase(v) || "yes".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v);
    }

    private static String shorten(Throwable x) {
        String m = x.getMessage();
        return m == null || m.length() == 0 ? x.getClass().getSimpleName() : m;
    }

    private void say(final String message) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(Toggle.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }
}
