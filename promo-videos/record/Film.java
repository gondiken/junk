package promo;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Films a game that runs without a window, in steps of 1/60 s. Drawing without a graphics card is slow, so only what is asked for is
 * drawn: -Dlook=30 keeps every 30th picture, to find the good moments; -Dcut=3-7.5,12-15 films just those seconds, each into a file
 * of its own, with sound, at -Dfps=60 or 30. Nothing in the game depends on what is drawn, so a second take is the same as the first.
 */
public final class Film {
    /** The part of the height at the top that phone apps cover with their own buttons: title screens keep their names out of it. */
    public static final float CLEAR = 0.075f;

    public interface Mixer { void render(short[] out, int frames); }

    private final int w, h, rate;
    private final Mixer mixer;
    private Process ff;
    private OutputStream pipe;
    private final int look = Integer.getInteger("look", 0), each = 60 / Integer.getInteger("fps", 60);
    private final int[][] cuts;
    private int cut;
    private final ByteArrayOutputStream heard = new ByteArrayOutputStream();
    private final String name;
    private final List<String> marks = new ArrayList<String>();
    /** The finger, in pixels from the top left, and how clearly it shows. */
    public float x, y;
    public boolean down;
    private float seen;
    public int n;

    public Film(String name, int w, int h, int rate, Mixer mixer) throws IOException {
        this.name = name; this.w = w; this.h = h; this.rate = rate; this.mixer = mixer;
        String[] c = System.getProperty("cut", "0-9999").split(",");
        cuts = new int[c.length][];
        for (int i = 0; i < c.length; i++) { String[] q = c[i].split("-"); cuts[i] = new int[]{Math.round(Float.parseFloat(q[0]) * 60), Math.round(Float.parseFloat(q[1]) * 60)}; }
    }

    /** Notes when something happens, for cutting. */
    public void mark(String what) { marks.add(String.format("%.2f %s", n / 60f, what)); }

    private boolean inside() { return look == 0 && cut < cuts.length && n >= cuts[cut][0]; }

    /** Whether the step that comes next has to be drawn. */
    public boolean wants() { return look > 0 ? n % look == 0 : inside() && (n - cuts[cut][0]) % each == 0; }

    /** All that was asked for is filmed. */
    public boolean done() { return look == 0 && cut >= cuts.length; }

    /** After every step. p is its picture, RGBA with the bottom row first as OpenGL gives it, if it was wanted. */
    public void frame(byte[] p) throws Exception {
        seen += ((down ? 1 : 0) - seen) * (down ? 0.45f : 0.18f);
        if (wants()) {
            if (ff == null) open();
            if (seen > 0.02f) finger(p);
            pipe.write(p);
        }
        boolean in = inside();
        n++;
        hear(in ? heard : null, rate, mixer, n);
        if (in && n >= cuts[cut][1]) end();
    }

    private String file() { return look > 0 ? name : name + "." + cut; }

    private void open() throws IOException {
        ff = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-r", look > 0 ? "2" : "" + 60 / each, "-i", "-",
            "-vf", "vflip", "-c:v", "libx264", "-preset", "veryfast", "-crf", "12", "-pix_fmt", "yuv420p", file() + ".mp4")
            .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        pipe = new BufferedOutputStream(ff.getOutputStream(), 1 << 20);
    }

    private void end() throws Exception {
        if (ff != null) { pipe.close(); ff.waitFor(); }
        ff = null;
        if (heard.size() > 0) wav(file() + ".wav", heard.toByteArray(), rate);
        heard.reset();
        cut++;
    }

    private static void hear(OutputStream o, int rate, Mixer m, int n) throws IOException {
        int f = (int) ((long) n * rate / 60 - (long) (n - 1) * rate / 60);
        short[] s = new short[f * 2];
        m.render(s, f);
        if (o == null) return;
        ByteBuffer q = ByteBuffer.allocate(s.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (short v : s) q.putShort(v);
        o.write(q.array());
    }

    /** A pale round fingertip with a soft dark rim, so that it reads on light and dark pictures. */
    private void finger(byte[] p) {
        float r = w * 0.040f * (1.25f - 0.25f * seen), out = r * 1.35f;
        for (int j = Math.max(0, (int) (y - out)); j <= Math.min(h - 1, (int) (y + out)); j++) for (int i = Math.max(0, (int) (x - out)); i <= Math.min(w - 1, (int) (x + out)); i++) {
            float d = (float) Math.hypot(i - x, j - y) / r;
            if (d > 1.35f) continue;
            float white = d < 0.96f ? (d > 0.84f ? 0.90f : 0.42f) : Math.max(0, 0.90f * (1 - (d - 0.96f) / 0.05f)), dark = d > 0.96f ? 0.30f * (1.35f - d) / 0.39f : 0;
            int o = ((h - 1 - j) * w + i) * 4;
            for (int c = 0; c < 3; c++) {
                float v = (p[o + c] & 255) * (1 - dark * seen);
                p[o + c] = (byte) (int) (v + (255 - v) * white * seen);
            }
        }
    }

    public void close() throws Exception {
        if (!done()) end();
        java.nio.file.Files.write(java.nio.file.Paths.get(name + ".txt"), marks, java.nio.charset.StandardCharsets.UTF_8);
        System.out.printf("%s: %.1f s%n", name, n / 60f);
        for (String m : marks) System.out.println("  " + m);
    }

    /** Only sound, for the music under a clip. */
    public static void bed(String file, float secs, int rate, Mixer m) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 1; i <= secs * 60; i++) hear(o, rate, m, i);
        wav(file, o.toByteArray(), rate);
    }

    private static void wav(String file, byte[] d, int rate) throws IOException {
        javax.sound.sampled.AudioFormat f = new javax.sound.sampled.AudioFormat(rate, 16, 2, true, false);
        javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(new ByteArrayInputStream(d), f, d.length / 4), javax.sound.sampled.AudioFileFormat.Type.WAVE, new File(file));
    }

    /** A recorded note for the clips: 32 kHz mono, as raw 16-bit samples. */
    public static short[] note(String file) throws IOException {
        byte[] b = java.nio.file.Files.readAllBytes(new File(System.getProperty("notes"), file).toPath());
        short[] s = new short[b.length / 2];
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s);
        return s;
    }

    public static Object get(Object o, String field) {
        try {
            Class<?> c = o instanceof Class ? (Class<?>) o : o.getClass();
            java.lang.reflect.Field f = c.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(o);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    public static void set(Object o, String field, Object v) {
        try {
            java.lang.reflect.Field f = o.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(o, v);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
}
