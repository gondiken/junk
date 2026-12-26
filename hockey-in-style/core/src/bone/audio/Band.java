package bone.audio;

import java.util.HashMap;
import bone.sim.U;

/** The rink band: reads the songs step by step and strikes the notes. */
final class Band {
    private static final Song[][] SONGS = {Song.PLAY, Song.MENU, Song.PARTY};
    private static final float[] LOUD = {0.58f, 0.76f, 0.80f};
    private static final String[] LEAD = {"organ", "brass", "fuzz", "twang", "piano", "bell"};
    /** Where a tune sits for each, in semitones over the middle C, how loud, and from where (-1 left, 1 right). */
    private static final int[] SEAT = {60, 60, 60, 60, 60, 72};
    private static final float[] GAIN = {0.56f, 0.58f, 0.60f, 0.64f, 0.70f, 0.5f}, PAN = {-0.10f, 0.14f, 0.05f, -0.08f, 0.10f, 0};
    /** Seconds in which a note dies away once it is let go. */
    private static final float[] TAIL = {0.03f, 0.05f, 0.05f, 0.10f, 0.09f, 0.3f};
    private static final String[][] FILLS = {
        {"9...9.7.8.8.9.99", "................", "................", "................"},
        {"................", "7.77............", "....8.88........", "........9.99.9.."},
        {"....9.......9.99", "........8.8.....", "................", "..............9."},
        {"9..9..9.........", "................", "..........9.9...", "............9999"},
    };

    /** One instrument, a note every few semitones. */
    private static final class Notes {
        int low, step;
        short[][] s;
    }

    private static final class Voice {
        short[] s;
        double at;
        float rate, l, r, env, fall;
        int hold;
        long age;
    }

    private final Notes[] lead = new Notes[Song.KINDS];
    private final Notes bass, pow, chug;
    private final short[] kick, snare, hat, open, crash, tamb, tomH, tomM, tomL, clap;
    private final Voice[] voices = new Voice[56];
    private long count;

    private int kind = -1;
    private Song song;
    /** Where in the song: the part, the bar in it, the step, and samples until the next step. */
    private int part, bar, step;
    private double wait;
    private final int[] last = {-1, -1, -1};
    private Song iced;
    private int icedPart;
    float lively = 0.3f;
    private int seed = 7;
    private final int[] c = new int[4], d = new int[4];

    // A small hall.
    private final float[][] comb = {new float[1187], new float[1361], new float[1531], new float[1723]}, pass = {new float[367], new float[449]};
    private final int[] combAt = new int[4], passAt = new int[2];
    private final float[] damp = new float[4];

    Band(HashMap<String, short[]> clips) {
        for (int i = 0; i < lead.length; i++) lead[i] = notes(clips, LEAD[i]);
        bass = notes(clips, "bass");
        pow = notes(clips, "pow");
        chug = notes(clips, "chug");
        kick = clips.get("~kick"); snare = clips.get("~snare"); hat = clips.get("~hat"); open = clips.get("~open"); crash = clips.get("~crash"); tamb = clips.get("~tamb");
        tomH = clips.get("~tomh"); tomM = clips.get("~tomm"); tomL = clips.get("~toml"); clap = clips.get("~clap");
        for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
    }

    private static Notes notes(HashMap<String, short[]> clips, String name) {
        Notes n = new Notes();
        java.util.TreeMap<Integer, short[]> all = new java.util.TreeMap<Integer, short[]>();
        for (String k : clips.keySet()) if (k.startsWith("~" + name + ".")) all.put(Integer.parseInt(k.substring(name.length() + 2)), clips.get(k));
        Integer[] at = all.keySet().toArray(new Integer[0]);
        n.low = at[0];
        n.step = at[1] - at[0];
        n.s = all.values().toArray(new short[0][]);
        return n;
    }

    int playing() { return kind < 0 ? -1 : kind * 10 + last[kind]; }
    String title() { return song == null ? "" : song.name; }

    void want(int k) {
        if (k == kind) return;
        boolean back = kind == Sound.PARTY && k == Sound.PLAY && iced != null;
        if (kind == Sound.PLAY) { iced = song; icedPart = part; }
        if (k == Sound.MENU) iced = null;
        kind = k;
        release(0.12f);
        if (k < 0) return;
        if (back) begin(iced, icedPart);
        else another();
    }

    void fresh() { iced = null; if (kind == Sound.PLAY) another(); }

    void another() {
        if (kind < 0) return;
        // The first song of a day is a different one from time to time.
        if (last[kind] < 0) last[kind] = (int) (System.nanoTime() / 1000 % 997) % SONGS[kind].length;
        last[kind] = (last[kind] + 1) % SONGS[kind].length;
        begin(SONGS[kind][last[kind]], 0);
    }

    private void begin(Song s, int p) {
        song = s;
        part = p;
        bar = step = 0;
        wait = 0;
    }

    private void release(float secs) { for (Voice v : voices) if (v.s != null) { v.hold = 0; v.fall = fall(secs); } }

    private static float fall(float secs) { return (float) Math.exp(-3 / (secs * Sound.RATE)); }

    private float some() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 16 & 0x7fff) / 32767f;
    }

    private void strike(short[] s, float gain, float pan, float rate, int hold, float tail) {
        Voice v = voices[0];
        for (Voice q : voices) {
            if (q.s == null) { v = q; break; }
            if (q.age < v.age) v = q;
        }
        v.s = s;
        v.at = 0;
        v.rate = rate;
        v.env = 1;
        v.hold = hold;
        v.fall = fall(tail);
        v.age = count++;
        gain *= LOUD[kind] * song.level * (0.92f + 0.16f * some());
        v.l = gain * Math.min(1, 1 - pan);
        v.r = gain * Math.min(1, 1 + pan);
    }

    private void drum(short[] s, char how, float gain, float pan) {
        if (how >= '1' && how <= '9') strike(s, gain * (how - '0') / 9f, pan, 0.985f + 0.03f * some(), Integer.MAX_VALUE, 1);
    }

    private void note(Notes n, float midi, float gain, float pan, int hold, float tail) {
        int i = Math.max(0, Math.min(n.s.length - 1, Math.round((midi - n.low) / n.step)));
        strike(n.s[i], gain, pan, (float) Math.pow(2, (midi - n.low - i * n.step) / 12), hold, tail);
    }

    private static int over(char q, int[] c) {
        switch (q) {
            case '1': return 0;
            case '3': return c[1];
            case '4': return -5;
            case '5': return 7;
            case '6': return 9;
            case '7': return 10;
            case '8': return 12;
            default: return -99;
        }
    }

    private double length(int k) {
        double s = Sound.RATE * 15.0 / (song.pace * (kind == Sound.PLAY && lively > 0.9f ? 1.06 : 1));
        return s * ((k & 1) == 0 ? 1 + song.swing : 1 - song.swing);
    }

    private int span(int from, int steps) {
        double n = 0;
        for (int i = 0; i < steps; i++) n += length(from + i);
        return (int) n;
    }

    private int bars(char p) { return p == 'i' ? 2 : p == 'g' ? Math.min(4, song.chordsA.length) : p == 'A' || p == 'a' || p == 'o' ? song.chordsA.length : song.chordsB.length; }

    private void play() {
        char p = song.order.charAt(part);
        boolean two = p == 'B' || p == 'b', all = p == 'a' || p == 'b', tune = p != 'i' && p != 'g', crowd = p == 'o', hush = kind == Sound.PLAY && lively < 0.1f;
        String[] chords = two ? song.chordsB : song.chordsA, notes = two ? song.b : song.a;
        // During a break only the organ, the bass and the clapping crowd go on.
        if (hush) { crowd = true; all = false; }
        int k = step, n = bars(p);
        Song.chord(chords[bar], k, c);
        boolean lastBar = bar == n - 1;
        String[] fill = lastBar && k >= 8 && !crowd ? FILLS[(part * 3 + last[kind]) % FILLS.length] : null;

        if (bar == 0 && k == 0 && !crowd && (all || part == 0)) strike(crash, 0.30f, 0.25f, 1, Integer.MAX_VALUE, 1);
        if (!crowd) {
            drum(kick, song.kick.charAt(k), 0.62f, 0);
            if (fill == null) drum(snare, song.snare.charAt(k), 0.50f, -0.04f);
            else {
                drum(snare, fill[0].charAt(k), 0.46f, -0.04f);
                drum(tomH, fill[1].charAt(k), 0.50f, -0.3f);
                drum(tomM, fill[2].charAt(k), 0.50f, 0.05f);
                drum(tomL, fill[3].charAt(k), 0.55f, 0.35f);
            }
            drum(hat, song.hat.charAt(k), 0.15f, 0.22f);
            drum(open, song.open.charAt(k), 0.13f, 0.22f);
            if (tune || bar > 0) drum(tamb, song.tamb.charAt(k), 0.15f, -0.3f);
            if (all || p == 'g') drum(clap, song.clap.charAt(k), 0.34f, 0);
        } else {
            // Stamp, stamp, clap.
            drum(kick, k == 0 || k == 4 ? '8' : '.', 0.6f, 0);
            drum(clap, k == 8 ? '9' : '.', 0.50f, 0);
        }

        char q = song.bass.charAt(k);
        int up = over(q, c);
        if (up > -99) {
            int m = 36 + song.key + c[0] + up;
            while (m > 50) m -= 12;
            while (m < 28) m += 12;
            int len = 1;
            while (k + len < 16 && song.bass.charAt(k + len) == '.' && len < 4) len++;
            note(bass, m, 0.50f, 0, (int) (span(k, len) * 0.92f), 0.04f);
        }

        q = song.guitar.charAt(k);
        if (q != '.' && !crowd && p != 'i') {
            float g = all ? 1 : 0.8f;
            if (q == 'P' || q == 'x') {
                int m = 36 + song.key + c[0], len = 1;
                while (m > 52) m -= 12;
                while (m < 40) m += 12;
                while (k + len < 16 && song.guitar.charAt(k + len) == '.') len++;
                if (q == 'P') { note(pow, m, 0.23f * g, -0.45f, span(k, len), 0.06f); note(pow, m + 0.07f, 0.23f * g, 0.45f, span(k, len), 0.06f); }
                else note(chug, m, 0.20f * g, (k & 2) == 0 ? -0.35f : 0.35f, Integer.MAX_VALUE, 1);
            } else for (int i = 1; i < 4; i++) note(lead[Song.TWANG], near(c[0] + (i == 3 ? 12 : c[i]), 64), (q == 'c' ? 0.13f : 0.08f) * g, 0.40f, span(k, 1), 0.04f);
        }

        q = song.hold.charAt(k);
        if (q != '.' && p != 'i' || crowd && k == 0) {
            int len = q == 'x' ? 1 : 15, who = crowd ? Song.ORGAN : song.keys;
            float g = q == 'h' || crowd ? 0.075f : 0.13f;
            for (int i = 0; i < 3; i++) note(lead[who], near(c[0] + (i == 0 ? 0 : c[i]), 60), g, -0.32f, (int) (span(k, len) * 1.1f), TAIL[who]);
        }

        // The horns answer where the tune takes a breath.
        q = song.riff.charAt(k);
        up = over(q, c);
        if (up > -99 && (all || p == 'g' && bar % 2 == 1)) for (int i = 0; i < 2; i++)
            note(lead[song.under], near(c[0] + up + (i == 0 ? 0 : -5), i == 0 ? 67 : 62), 0.20f, 0.35f, (int) (span(k, 2) * 0.7f), TAIL[song.under]);

        if (tune && !hush) {
            String line = notes[bar];
            int m = Song.note(Song.at(line, k));
            if (m > -99) {
                int who = crowd ? Song.ORGAN : song.lead[(two ? 1 : 0) + (all ? 2 : 0)], len = Song.hold(line, k);
                // A note at the end of a bar rings into the next one.
                int hold = (int) (span(k, len) * (len <= 2 ? 0.86f : 0.93f));
                float g = GAIN[who] * (k % 4 == 0 ? 1 : 0.88f);
                int at = m + song.key + SEAT[who];
                note(lead[who], at, g, PAN[who], hold, TAIL[who]);
                if (all) {
                    // A second voice a third or a sixth below, on a note of the chord.
                    int best = -99;
                    for (int i = 0; i < 4; i++) for (int o = -24; o <= 24; o += 12) {
                        int t = c[0] + (i == 0 ? 0 : c[i]) + o, gap = m - t;
                        if (gap >= 3 && gap <= 9 && t > best) best = t;
                    }
                    int by = who == Song.BRASS || who == Song.FUZZ || who == Song.TWANG ? who : Song.BRASS;
                    if (best > -99) note(lead[by], best + song.key + SEAT[by], GAIN[by] * 0.45f, -PAN[who] - 0.2f, hold, TAIL[by]);
                }
            }
        }

        if (++step == 16) {
            step = 0;
            if (++bar == n) {
                bar = 0;
                if (++part == song.order.length()) {
                    // In the menus a song is played once and the next one follows; on the ice too.
                    another();
                }
            }
        }
    }

    /** A note of the chord, moved by octaves to sit close to a place on the keys. */
    private float near(int up, int home) {
        int m = 60 + song.key + up;
        while (m > home + 6) m -= 12;
        while (m < home - 5) m += 12;
        return m;
    }

    void next(float[] out) {
        if (kind >= 0) {
            if (wait <= 0) {
                int k = step;
                Song s = song;
                double l = length(k);
                play();
                wait += l;
                if (song != s && wait < 0) wait = 0;
            }
            wait--;
        }
        float l = 0, r = 0;
        for (Voice v : voices) {
            if (v.s == null) continue;
            int i = (int) v.at;
            if (i >= v.s.length - 1 || v.env < 0.002f) { v.s = null; continue; }
            float f = (float) (v.at - i), x = (v.s[i] + (v.s[i + 1] - v.s[i]) * f) * v.env;
            l += x * v.l;
            r += x * v.r;
            v.at += v.rate;
            if (v.hold > 0) v.hold--;
            else v.env *= v.fall;
        }
        float in = (l + r) * 0.09f, wet = 0;
        for (int i = 0; i < 4; i++) {
            float[] b = comb[i];
            float y = b[combAt[i]];
            damp[i] += (y - damp[i]) * 0.55f;
            b[combAt[i]] = in + damp[i] * 0.74f + 1e-9f;
            if (++combAt[i] == b.length) combAt[i] = 0;
            wet += y;
        }
        float side = 0;
        for (int i = 0; i < 2; i++) {
            float[] b = pass[i];
            float y = b[passAt[i]], w = wet + y * 0.5f;
            b[passAt[i]] = w;
            if (++passAt[i] == b.length) passAt[i] = 0;
            wet = y - w * 0.5f;
            if (i == 0) side = wet;
        }
        out[0] = soft(l + wet);
        out[1] = soft(r + side);
    }

    /** The whole band leans on one another instead of cracking. */
    private static float soft(float x) {
        float a = x / 26000;
        a = U.clamp(a, -1.5f, 1.5f);
        return (a - a * a * a * 0.148f) * 26000;
    }
}
