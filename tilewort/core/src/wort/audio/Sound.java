package wort.audio;

import java.util.ArrayList;
import java.util.List;
import wort.gfx.Assets;

/** Plays the recordings: effects, a place's own sounds, and the music, mixed into one stereo stream with a small room. */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PLANT = 1, TAKE = 2, BLOOM = 3, SNIP = 4, RUSTLE = 5, PLOP = 6, WIN = 7, LOSE = 8, LIFT = 9;
    private static final int HARP = 0, GUITAR = 1, KALIMBA = 2, GLASS = 3;
    private static final int VOICES = 40;

    private static final class Clip {
        String name;
        int rate, note;
        boolean looped;
        short[] data;
    }

    private static final class Voice {
        Clip clip;
        double at, step;
        float left, right, wet, delay;
        boolean music;
    }

    private static final class Event {
        double beat;
        /** Notes of a chord, or null for a single note. */
        int[] chord;
        int instrument, note;
        float loud;
    }

    private static final class Piece {
        double tempo, length;
        final List<Event> events = new ArrayList<Event>();
    }

    private final List<Clip> clips = new ArrayList<Clip>();
    private final List<List<Clip>> instruments = new ArrayList<List<Clip>>();
    private final List<Piece> pieces = new ArrayList<Piece>();
    private final Voice[] voices = new Voice[VOICES];
    /** Set by the settings page; read by the sound thread. */
    public volatile boolean music = true, effects = true;
    /** Another app is playing: the game's own music stays out of its way. */
    public volatile boolean otherMusic;

    private int piece = -1, wanted = -1, nextEvent;
    private double beat;
    private float musicGain, placeGain = 0;
    private Clip placeClip;
    private double placeAt;
    private int[] chord = {0, 4, 7};
    private float[] mix = new float[0], send = new float[0];
    private final float[][] comb = new float[6][];
    private final float[] damp = new float[6];
    private final int[] combAt = new int[6];
    private static final int[] LENGTHS = {1687, 1931, 2293, 1741, 2017, 2371};

    private Assets assets;
    private volatile boolean ready;

    public Sound(Assets assets) {
        this.assets = assets;
    }

    /** Unpacks the recordings; the sound thread does this, so that the first page need not wait. */
    private void load() {
        byte[] b = assets.bytes("sounds.bin");
        int[] p = {0};
        int n = integer(b, p);
        for (int i = 0; i < n; i++) {
            Clip c = new Clip();
            int l = integer(b, p);
            c.name = new String(b, p[0], l);
            p[0] += l;
            c.rate = integer(b, p);
            c.note = integer(b, p);
            c.looped = integer(b, p) != 0;
            c.data = decode(b, p, integer(b, p));
            clips.add(c);
        }
        for (String name : new String[]{"harp", "guitar", "kalimba", "glass"}) {
            List<Clip> l = new ArrayList<Clip>();
            for (Clip c : clips) if (c.name.equals(name)) l.add(c);
            instruments.add(l);
        }
        for (String line : assets.text("music.txt").trim().split("\n")) {
            String[] f = line.split(" ");
            if (f[0].equals("piece")) {
                Piece q = new Piece();
                q.tempo = Double.parseDouble(f[2]);
                q.length = Double.parseDouble(f[3]);
                pieces.add(q);
                continue;
            }
            Event e = new Event();
            e.beat = Double.parseDouble(f[0]);
            if (f[1].equals("c")) {
                e.chord = new int[f.length - 3];
                for (int i = 3; i < f.length; i++) e.chord[i - 3] = Integer.parseInt(f[i]);
            } else {
                e.instrument = Integer.parseInt(f[2]);
                e.note = Integer.parseInt(f[3]);
                e.loud = Float.parseFloat(f[4]);
            }
            pieces.get(pieces.size() - 1).events.add(e);
        }
        for (int i = 0; i < 6; i++) comb[i] = new float[LENGTHS[i]];
        assets = null;
        ready = true;
    }

    private static int integer(byte[] b, int[] p) {
        int v = 0;
        for (int i = 0; i < 4; i++) v = v << 8 | b[p[0]++] & 255;
        return v;
    }

    private static short[] decode(byte[] b, int[] p, int n) {
        short[] out = new short[n];
        int v = 0, i = 0;
        for (int k = 0; k < n; k++) {
            int c = (k & 1) == 0 ? b[p[0]] & 15 : b[p[0]++] >> 4 & 15;
            int s = STEP[i], d = s >> 3;
            if ((c & 4) != 0) d += s;
            if ((c & 2) != 0) d += s >> 1;
            if ((c & 1) != 0) d += s >> 2;
            v = Math.max(-32768, Math.min(32767, (c & 8) != 0 ? v - d : v + d));
            i = Math.max(0, Math.min(88, i + ((c & 4) == 0 ? -1 : ((c & 3) + 1) * 2)));
            out[k] = (short) v;
        }
        if ((n & 1) != 0) p[0]++;
        return out;
    }

    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107,
        118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411,
        1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635,
        13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};

    // ---- What the game asks for ----

    private Clip clip(String name) {
        for (Clip c : clips) if (c.name.equals(name)) return c;
        throw new IllegalArgumentException(name);
    }

    public synchronized void play(int what, float loud, float pan) {
        if (!effects || !ready) return;
        switch (what) {
            case TAP: start(clip("tap"), 1, loud * .55f, pan, .10f, 0, false); break;
            case PLANT:
                start(clip("plate"), .94 + .03 * (turn++ % 5), loud * .42f, pan, .18f, 0, false);
                break;
            case TAKE:
                start(clip("plop"), .90 + .08 * (turn++ % 4), loud * .55f, pan, .25f, 0, false);
                break;
            case BLOOM: {
                int root = 72 + tone(0);
                note(HARP, root, loud * .55f, pan, .5f, 0, false);
                note(HARP, 72 + tone(1), loud * .45f, pan, .5f, .08f, false);
                note(HARP, 72 + tone(2), loud * .45f, pan, .5f, .16f, false);
                break;
            }
            case SNIP: start(clip("snip"), 1, loud * .7f, pan, .12f, 0, false); break;
            case RUSTLE: start(clip("leaf"), 1.05, loud * .6f, pan, .15f, 0, false); break;
            case PLOP: start(clip("drip"), .8, loud * .7f, pan, .3f, 0, false); break;
            case LIFT: start(clip("lift"), 1.25, loud * .5f, pan, .12f, 0, false); break;
            case WIN:
                for (int i = 0; i < 9; i++) note(HARP, 60 + tone(i % 3) + 12 * (i / 3), .40f + .03f * i, (i - 4) * .12f, .5f, i * .095f, false);
                start(clip("plate2"), 1, .35f, 0, .4f, .9f, false);
                break;
            case LOSE:
                note(GUITAR, 57 + tone(1), .5f, -.1f, .4f, 0, false);
                note(GUITAR, 45 + tone(0), .55f, .1f, .4f, .34f, false);
                break;
            default:
        }
    }

    private int turn;

    /** The tones of the chord that sounds just now, lowest first. */
    private int tone(int i) {
        return chord[i % chord.length];
    }

    /** One plucked note that fits the music; step picks which. */
    public synchronized void note(int step, float loud, float pan) {
        if (!effects || !ready) return;
        int s = Math.abs(step) % 6;
        note(KALIMBA, 60 + tone(s % 3) + (s > 2 ? 12 : 0), loud * .8f, pan, .3f, 0, false);
    }

    /** Moves to a garden: its music and its own sounds. */
    public synchronized void place(int garden) {
        wanted = garden;
    }

    private void note(int instrument, int note, float loud, float pan, float wet, float delay, boolean music) {
        Clip best = null;
        for (Clip c : instruments.get(instrument)) if (best == null || Math.abs(c.note - note) < Math.abs(best.note - note)) best = c;
        // The recorded harp stands a little below the other instruments.
        start(best, Math.pow(2, (note - best.note + (instrument == HARP ? .08 : 0)) / 12.), loud, pan, wet, delay, music);
    }

    private void start(Clip c, double speed, float loud, float pan, float wet, float delay, boolean music) {
        int slot = 0;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (voices[i] == null) {
                slot = i;
                break;
            }
            double done = voices[i].at / voices[i].clip.data.length;
            if (done > most) {
                most = done;
                slot = i;
            }
        }
        Voice v = new Voice();
        v.clip = c;
        v.step = speed * c.rate / RATE;
        float a = (Math.max(-1, Math.min(1, pan)) * .7f + 1) * (float) Math.PI / 4;
        v.left = loud * (float) Math.cos(a) * 1.41f;
        v.right = loud * (float) Math.sin(a) * 1.41f;
        v.wet = wet;
        v.delay = delay * RATE;
        v.music = music;
        voices[slot] = v;
    }

    // ---- Mixing ----

    /** Fills a buffer with frames of left and right. */
    public void render(short[] out, int frames) {
        if (!ready) load();
        fill(out, frames);
    }

    private synchronized void fill(short[] out, int frames) {
        if (mix.length < frames * 2) {
            mix = new float[frames * 2];
            send = new float[frames * 2];
        }
        for (int i = 0; i < frames * 2; i++) mix[i] = send[i] = 0;
        float dt = frames / (float) RATE;
        boolean plays = music && !otherMusic;
        if (wanted != piece) {
            musicGain = Math.max(0, musicGain - dt * 1.4f);
            placeGain = Math.max(0, placeGain - dt * 1.4f);
            if (musicGain <= 0 && placeGain <= 0) {
                piece = wanted;
                beat = -2;
                nextEvent = 0;
                placeClip = clip("place" + piece);
                placeAt = 0;
                for (int i = 0; i < VOICES; i++) if (voices[i] != null && voices[i].music) voices[i] = null;
            }
        } else if (piece >= 0) {
            musicGain = plays ? Math.min(1, musicGain + dt) : Math.max(0, musicGain - dt * 2);
            placeGain = effects ? Math.min(1, placeGain + dt * .5f) : Math.max(0, placeGain - dt * 2);
        }
        if (piece >= 0 && (plays || musicGain > 0)) advance(dt);
        for (int i = 0; i < VOICES; i++) if (voices[i] != null && !add(voices[i], frames)) voices[i] = null;
        if (placeClip != null && placeGain > 0) {
            short[] d = placeClip.data;
            double step = placeClip.rate / (double) RATE;
            float g = placeGain * .20f / 32768;
            for (int i = 0; i < frames; i++) {
                int k = (int) placeAt;
                float f = (float) (placeAt - k), s = (d[k] * (1 - f) + d[(k + 1) % d.length] * f) * g;
                mix[i * 2] += s * .9f;
                mix[i * 2 + 1] += s;
                placeAt += step;
                if (placeAt >= d.length) placeAt -= d.length;
            }
        }
        // A small tiled courtyard: three short echoes for each ear that lose their edge as they go round.
        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < 6; c++) {
                float[] line = comb[c];
                int side = c < 3 ? 0 : 1;
                float y = line[combAt[c]];
                damp[c] += (y - damp[c]) * .42f;
                line[combAt[c]] = send[i * 2 + side] + damp[c] * .74f;
                if (++combAt[c] == line.length) combAt[c] = 0;
                mix[i * 2 + side] += y * .30f;
            }
            for (int s = 0; s < 2; s++) {
                float v = mix[i * 2 + s] * .95f;
                // Rounds off peaks instead of cutting them.
                v = v > .7f ? .7f + (v - .7f) / (1 + (v - .7f) * 3) : v < -.7f ? -.7f + (v + .7f) / (1 - (v + .7f) * 3) : v;
                out[i * 2 + s] = (short) (Math.max(-1, Math.min(1, v)) * 32000);
            }
        }
    }

    private void advance(float dt) {
        Piece q = pieces.get(piece);
        beat += dt * q.tempo / 60;
        while (nextEvent < q.events.size() && q.events.get(nextEvent).beat <= beat) {
            Event e = q.events.get(nextEvent++);
            if (e.chord != null) chord = e.chord;
            else note(e.instrument, e.note, e.loud * (e.instrument == GLASS ? .34f : e.instrument == KALIMBA ? .62f : .60f),
                e.instrument == HARP ? .25f : e.instrument == GUITAR ? -.22f : 0, .45f, 0, true);
        }
        if (beat > q.length) {
            beat -= q.length;
            nextEvent = 0;
        }
    }

    private boolean add(Voice v, int frames) {
        short[] d = v.clip.data;
        float g = (v.music ? musicGain * .80f : 1) / 32768;
        for (int i = 0; i < frames; i++) {
            if (v.delay > 0) {
                v.delay--;
                continue;
            }
            int k = (int) v.at;
            if (k + 2 >= d.length) return false;
            float f = (float) (v.at - k);
            float a = k > 0 ? d[k - 1] : 0, b = d[k], c = d[k + 1], e = d[k + 2];
            float s = b + .5f * f * (c - a + f * (2 * a - 5 * b + 4 * c - e + f * (3 * (b - c) + e - a)));
            s *= g;
            float l = s * v.left, r = s * v.right;
            mix[i * 2] += l;
            mix[i * 2 + 1] += r;
            send[i * 2] += l * v.wet;
            send[i * 2 + 1] += r * v.wet;
            v.at += v.step;
        }
        return true;
    }
}
