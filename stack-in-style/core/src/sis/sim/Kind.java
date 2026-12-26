package sis.sim;

import java.util.StringTokenizer;

/** One modelled thing: its picture, its solid outline and, for animals, its habit. */
public final class Kind {
    public static final int NONE = 0, WALK = 1, UPRIGHT = 2, STICK = 3, PRICK = 4, SLIP = 5, HOP = 6, EGG = 7;
    public static final float SIZE = 0.85f;
    /** The animals in the order they are saved and won; add new ones only at the end. */
    public static final String[] ANIMAL = {"elephant", "pig", "croc", "bear", "rabbit", "whale", "cat", "tortoise", "dachs", "penguin", "snail", "frog",
        "giraffe", "hedgehog", "camel", "hen", "puffer", "monkey"};
    public static final int COUNT = ANIMAL.length, EGG_KIND = COUNT;

    public String name;
    public int w, h, coats, id = -1;
    /** Lower left corner of the picture and its width, in the model's own measure. */
    public float x0, y0, size, weight;
    /** Eyes: x, y, radius each, and the colour of the lid. */
    public float[] eye;
    public int[] lid;
    public Shape shape;
    public float scale = 1;
    public int habit;

    static Kind read(String line) {
        StringTokenizer t = new StringTokenizer(line);
        Kind k = new Kind();
        k.name = t.nextToken();
        k.w = Integer.parseInt(t.nextToken()); k.h = Integer.parseInt(t.nextToken());
        k.x0 = f(t); k.y0 = f(t); k.size = f(t); k.weight = f(t);
        k.coats = Integer.parseInt(t.nextToken());
        int n = Integer.parseInt(t.nextToken());
        k.eye = new float[3 * n]; k.lid = new int[n];
        for (int i = 0; i < n; i++) { for (int j = 0; j < 3; j++) k.eye[3 * i + j] = f(t); k.lid[i] = Integer.parseInt(t.nextToken(), 16); }
        for (int i = 0; i < COUNT; i++) if (ANIMAL[i].equals(k.name)) k.id = i;
        if (k.name.equals("egg")) k.id = EGG_KIND;
        if (k.id >= 0) k.scale = SIZE;
        n = Integer.parseInt(t.nextToken());
        if (n > 0) {
            float[][] p = new float[n][];
            for (int i = 0; i < n; i++) { p[i] = new float[2 * Integer.parseInt(t.nextToken())]; for (int j = 0; j < p[i].length; j++) p[i][j] = f(t) * k.scale; }
            k.shape = new Shape(p);
        }
        if (k.name.equals("tortoise")) k.habit = WALK;
        if (k.name.equals("cat")) k.habit = UPRIGHT;
        if (k.name.equals("snail")) k.habit = STICK;
        if (k.name.equals("hedgehog")) k.habit = PRICK;
        if (k.name.equals("penguin")) k.habit = SLIP;
        if (k.name.equals("frog")) k.habit = HOP;
        if (k.name.equals("hen")) k.habit = EGG;
        return k;
    }

    private static float f(StringTokenizer t) { return Float.parseFloat(t.nextToken()); }

    /** Every model, animals first in saved order. */
    public static Kind[] all(String text) {
        String[] l = text.split("\n");
        Kind[] read = new Kind[l.length], out = new Kind[l.length];
        int n = COUNT + 1;
        for (int i = 0; i < l.length; i++) read[i] = read(l[i]);
        for (Kind k : read) if (k.id >= 0) out[k.id] = k; else out[n++] = k;
        return out;
    }

    public static Kind find(Kind[] all, String name) {
        for (Kind k : all) if (k.name.equals(name)) return k;
        throw new IllegalArgumentException(name);
    }
}
