package bone.audio;

import java.io.*;

/** Looks over the songs of the band and measures them; with a folder, writes each to a WAV file: Songs [folder]. */
public final class Songs {
    private static int bad;
    private static void say(String s) { bad++; System.out.println("  FAULT " + s); }

    private static void look(Song s, String theme, String[] chords, String[] bars) {
        String at = s.name + " " + theme;
        if (chords.length != bars.length) { say(at + ": " + chords.length + " chords, " + bars.length + " bars"); return; }
        int last = -99;
        String open = null;
        int[] c = new int[4];
        for (int b = 0; b < bars.length; b++) {
            if (bars[b].length() != 8 && bars[b].length() != 16) { say(at + " bar " + (b + 1) + ": " + bars[b]); continue; }
            for (int k = 0; k < 16; k++) {
                char q = Song.at(bars[b], k);
                int n = Song.note(q);
                if (n == -99) { if (q != '-' && q != '.') say(at + " sign " + q); continue; }
                if (last != -99 && Math.abs(n - last) > 12) say(at + " leaps " + (n - last) + " in bar " + (b + 1));
                // A note beside the chord is fine when it steps on at once to the next one.
                if (open != null && Math.abs(n - last) > 2) say(open);
                open = null;
                last = n;
                Song.chord(chords[b], k, c);
                boolean rub = false, in = false;
                for (int i = 0; i < 4; i++) { int d = ((n - c[0] - (i == 0 ? 0 : c[i])) % 12 + 12) % 12; if (d == 1) rub = true; if (d == 0) in = true; }
                String why = at + " bar " + (b + 1) + " step " + k + ": " + q + " rubs against " + chords[b];
                if (rub && !in && (k == 0 || Song.hold(bars[b], k) > 4)) say(why);
                else if (rub && !in && (Song.hold(bars[b], k) == 4 || k % 8 == 0)) open = why;
            }
        }
    }

    public static void main(String[] a) throws Exception {
        bone.desktop.Desk.assets();
        Song[][] all = {Song.PLAY, Song.MENU, Song.PARTY};
        String[] kind = {"ice", "page", "win"};
        for (int k = 0; k < 3; k++) for (int i = 0; i < all[k].length; i++) {
            Song s = all[k][i];
            look(s, "A", s.chordsA, s.a);
            look(s, "B", s.chordsB, s.b);
            for (String l : new String[]{s.bass, s.guitar, s.hold, s.riff, s.kick, s.snare, s.hat, s.open, s.clap, s.tamb}) if (l.length() != 16) say(s.name + " has a line of " + l.length() + ": " + l);
            Sound sound = new Sound();
            sound.music(k);
            for (int n = 0; n < 20 && !sound.title().equals(s.name); n++) sound.another();
            sound.lively(0.8f);
            short[] b = new short[640];
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            double low = 0, sum = 0, lowest = 99, most = -99, part = 0;
            float limit = 1;
            int f = 0, peak = 0;
            for (; sound.title().equals(s.name); f++) {
                sound.render(b, 320);
                // Low notes count for less, as they do to an ear and to a phone.
                for (int j = 0; j < 640; j += 2) { double v = (b[j] + b[j + 1]) / 2.0; low += (v - low) * 0.06; v = (v - low) * (v - low); sum += v; part += v; }
                for (short v : b) { peak = Math.max(peak, Math.abs(v)); o.write(v & 255); o.write(v >> 8); }
                if (f % 400 == 399) { double d = 10 * Math.log10(part / 128000 / 1e9); if (f > 400) { lowest = Math.min(lowest, d); most = Math.max(most, d); } part = 0; }
                limit = Math.min(limit, sound.limit);
            }
            System.out.printf("%-5s %-22s %3d s  %.1f dB (%.1f to %.1f)  peak %d  pressed to %.2f%n", kind[k], s.name, f / 100, 10 * Math.log10(sum / f / 320 / 1e9), lowest, most, peak, limit);
            if (a.length > 0) try (DataOutputStream w = new DataOutputStream(new FileOutputStream(new File(a[0], kind[k] + (i + 1) + ".wav")))) {
                byte[] d = o.toByteArray();
                java.nio.ByteBuffer h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                h.put("RIFF".getBytes()).putInt(36 + d.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(Sound.RATE).putInt(Sound.RATE * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(d.length);
                w.write(h.array());
                w.write(d);
            }
        }
        System.out.println(bad == 0 ? "songs: OK" : "songs: " + bad + " faults");
        if (bad > 0) System.exit(1);
    }
}
