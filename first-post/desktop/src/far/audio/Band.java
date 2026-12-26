package far.audio;

import java.io.*;

/** Looks over the songs of the band, and writes each to a WAV file to listen to: Band [folder]. */
public final class Band {
    static int bad;
    static void say(String s) { bad++; System.out.println("  FAULT " + s); }

    static void look(String name, Song s) {
        String[] lines = {s.bass, s.strum, s.arp, s.kick, s.clap, s.block, s.shake, s.tick};
        for (String l : lines) if (l != null && l.length() != 16) say(name + " has a line of " + l.length() + ": " + l);
        int[] c = new int[4];
        for (int th = 0; th < 2; th++) {
            String[] ch = th == 0 ? s.chordsA : s.chordsB, t = th == 0 ? s.a : s.b;
            if (ch.length != 8 || t.length != 8) { say(name + " theme " + th + " has " + ch.length + " chords and " + t.length + " bars"); continue; }
            int last = -99;
            for (int b = 0; b < 8; b++) {
                if (t[b].length() != 8 && t[b].length() != 16) { say(name + " bar " + b + ": " + t[b]); continue; }
                for (int k = 0; k < 16; k++) {
                    char q = Song.at(t[b], k);
                    int n = Song.note(q);
                    if (n == -99) { if (q != '-' && q != '.') say(name + " sign " + q); continue; }
                    if (last != -99 && Math.abs(n - last) > 12) say(name + " leaps " + (n - last) + " in theme " + th + " bar " + b);
                    last = n;
                    int len = 1;
                    while (k + len < 16 && Song.at(t[b], k + len) == '-') len++;
                    Song.chord(ch[b], k, c);
                    boolean rub = false, in = false;
                    for (int i = 0; i < 4; i++) { int d = ((n - c[0] - (i == 0 ? 0 : c[i])) % 12 + 12) % 12; if (d == 1) rub = true; if (d == 0) in = true; }
                    if (rub && !in && (len >= 4 || k % 8 == 0)) say(name + " theme " + th + " bar " + b + " step " + k + ": " + q + " rubs against " + ch[b]);
                }
            }
        }
    }

    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime();
        new Sound();
        System.out.println("made in " + (System.nanoTime() - t0) / 1000000 + " ms");
        for (int p = 0; p < 2; p++) {
            Song[] all = p == 0 ? Song.MENU : Song.PARTY;
            for (int i = 0; i < all.length; i++) {
                String name = (p == 0 ? "menu" : "goal") + (i + 1);
                look(name, all[i]);
                for (int round = 0; round < 2; round++) {
                    Sound s = new Sound();
                    s.ambience = 0; s.place = 0; s.music = 0.6f;
                    s.menus = s.parties = i + round * all.length;
                    s.scene = p == 0 ? Sound.MENU : Sound.PARTY;
                    if (p == 1) { s.heat = 1; s.lift(); }
                    int bars = 0;
                    for (char k : all[i].order[round].toCharArray()) bars += k == 'i' ? 4 : 8;
                    int len = (int) (bars * 240 / all[i].pace * 60);
                    short[] b = new short[1600];
                    ByteArrayOutputStream o = new ByteArrayOutputStream();
                    double e = 0, lx = 0; int peak = 0;
                    for (int f = 0; f < len; f++) {
                        s.render(b, 800);
                        // Low notes count for less, as they do to an ear and to a phone.
                        for (int k = 0; k < 1600; k += 2) { double v = (b[k] + b[k + 1]) / 2.0; lx += (v - lx) * 0.04; e += (v - lx) * (v - lx); }
                        for (short v : b) { peak = Math.max(peak, Math.abs(v)); o.write(v & 255); o.write(v >> 8); }
                    }
                    int next = p == 0 ? s.menus : s.parties;
                    System.out.printf("%s round %d: %d s, loudness %.0f, peak %d, songs begun %d%n", name, round, len / 60, Math.sqrt(e / len / 800), peak, next);
                    if (peak > 31000) say(name + " is too loud");
                    if (a.length > 0) try (DataOutputStream w = new DataOutputStream(new FileOutputStream(new File(a[0], name + (round == 0 ? "" : "b") + ".wav")))) {
                        byte[] d = o.toByteArray();
                        java.nio.ByteBuffer h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                        h.put("RIFF".getBytes()).putInt(36 + d.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(Sound.RATE).putInt(Sound.RATE * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(d.length);
                        w.write(h.array()); w.write(d);
                    }
                }
            }
        }
        System.out.println(bad == 0 ? "songs: OK" : "songs: " + bad + " faults");
        if (bad > 0) System.exit(1);
    }
}
