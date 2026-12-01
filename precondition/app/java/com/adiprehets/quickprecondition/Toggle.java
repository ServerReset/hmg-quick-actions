package com.adiprehets.quickprecondition;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Map;

import hmgapi.client.HmgApi;

/**
 * One press, one decision. Reads the car's own conditioning state, then either asks for a
 * start or a stop, and says exactly what happened and why.
 */
public final class Toggle extends Activity {

    private static final String PREF = "quick-precondition";
    private static final String FORCE_AT = "force_at";      // when a "warm" refusal was seen
    private static final long FORCE_WINDOW_MS = 60 * 1000L;
    private static final int CALL_TIMEOUT_MS = 20000;

    /** a second press while the first is still talking to HMG-API: one command, not two */
    private static volatile boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (busy) {
            say("Precondition: still working\nGive it a moment, then press again.");
            return;
        }
        busy = true;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try { act(); } finally { busy = false; }
            }
        }, "quick-precondition");
        t.setDaemon(true);
        t.start();
    }

    private void act() {
        try {
            HmgApi api = HmgApi.connect().timeout(CALL_TIMEOUT_MS);
            if (!api.available()) {
                say("Precondition: nothing sent\nHMG-API isn't running, so the car wasn't asked.");
                return;
            }

            Map<String, String> v = null;
            try {
                v = api.vehicle("conditioning.state", "hv.soc", "hv.battery_temp_min");
            } catch (Exception ignored) {
                // an older build without one of these readings: the rest still works
            }

            String st = v == null ? null : v.get("conditioning.state");
            if (st == null || st.length() == 0 || "unknown".equals(st)) {
                String s = api.command("conditioning", "status");
                if (s != null && s.startsWith("ok ")) {
                    String rest = s.substring(3).trim();
                    int sp = rest.indexOf(' ');
                    st = sp < 0 ? rest : rest.substring(0, sp);
                }
            }

            boolean on = "active".equals(st) || "requested".equals(st)
                    || "waiting".equals(st) || "stopping".equals(st);
            String pack = pack(v);

            if (on) {
                String who = owner(api);
                String r = api.command("conditioning", "stop");
                if (ok(r)) {
                    say("Precondition: OFF\nStopped"
                            + (who == null ? "" : " — it was started by " + who)
                            + ".\nAutomatic starts stay paused until you press again.");
                } else {
                    say("Precondition: still ON\n" + why(r));
                }
                return;
            }

            boolean force = System.currentTimeMillis() - pref().getLong(FORCE_AT, 0L) < FORCE_WINDOW_MS;
            String r = force
                    ? api.command("conditioning", "start", "warm")
                    : api.command("conditioning", "start");
            if (ok(r)) {
                pref().edit().putLong(FORCE_AT, 0L).apply();
                say("Precondition: ON\nHeating the battery"
                        + pack + (force ? ", forced past the warm check" : "")
                        + ".\nPress again to stop.");
                return;
            }
            if (r != null && r.indexOf("warm") >= 0) {
                pref().edit().putLong(FORCE_AT, System.currentTimeMillis()).apply();
                say("Precondition: not started\nBattery is already warm"
                        + (pack.isEmpty() ? "" : pack) + " — press again within a minute to force it.");
                return;
            }
            say("Precondition: not started\n" + why(r));
        } catch (Throwable x) {
            say("Precondition: nothing sent\nCan't reach HMG-API: " + shorten(x));
        }
    }

    /** " (62%, pack 8 °C)" when the car reports them, "" otherwise */
    private static String pack(Map<String, String> v) {
        if (v == null) return "";
        String soc = v.get("hv.soc"), temp = v.get("hv.battery_temp_min");
        boolean haveSoc = soc != null && soc.length() > 0 && !"unknown".equals(soc);
        boolean haveTemp = temp != null && temp.length() > 0 && !"unknown".equals(temp);
        if (!haveSoc && !haveTemp) return "";
        StringBuilder b = new StringBuilder(" (");
        if (haveSoc) b.append(trimPercent(soc)).append('%');
        if (haveSoc && haveTemp) b.append(", ");
        if (haveTemp) b.append("pack ").append(trimNumber(temp)).append(" °C");
        return b.append(')').toString();
    }

    private static String trimPercent(String s) {
        try { return String.valueOf(Math.round(Double.parseDouble(s.trim()))); }
        catch (Exception e) { return s.trim(); }
    }

    private static String trimNumber(String s) {
        try { return String.valueOf(Math.round(Double.parseDouble(s.trim()))); }
        catch (Exception e) { return s.trim(); }
    }

    /** who holds conditioning right now ("wireless-carplay-aa"), or null when it's not someone else */
    private static String owner(HmgApi api) {
        try {
            String s = api.command("conditioning", "status");
            if (s == null) return null;
            int l = s.indexOf('('), r = s.indexOf(')');
            if (l < 0 || r < l) return null;
            String who = s.substring(l + 1, r).trim();
            return who.length() == 0 || "quick-precondition".equals(who) ? null : who;
        } catch (Exception e) {
            return null;
        }
    }

    private SharedPreferences pref() { return getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    private static boolean ok(String r) { return r != null && r.startsWith("ok"); }

    private static String shorten(Throwable x) {
        String m = x.getMessage();
        return m == null || m.length() == 0 ? x.getClass().getSimpleName() : m;
    }

    /** the car's or HMG-API's own reason, in plainer words where it's short enough */
    private static String why(String r) {
        if (r == null) return "no answer from the car.";
        String s = r.startsWith("refused:") ? r.substring(8).trim() : r;
        if (s.indexOf("READY") >= 0) return "The car isn't fully on yet — it must be READY.";
        if (s.indexOf("Battery Conditioning is off") >= 0)
            return "Battery Conditioning is switched off in the car's EV settings.";
        if (s.indexOf("already conditioning") >= 0) return "Something else is already conditioning the battery.";
        if (s.indexOf("waiting for the owner") >= 0)
            return "HMG-API is asking on screen whether this may use car commands — answer it, then press again.";
        return s + (s.endsWith(".") ? "" : ".");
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
