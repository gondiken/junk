package umber.gfx;

/** Water and wind: strokes that move over the finished paint. Everything in it has a place in the world, so nothing slides with the view. */
public final class Weather {
    private final Paint paint;
    private static final int DEEP = 0x173A4C, DEEPER = 0x255A70, FILM = 0x4F93AC, PALE = 0xBFE6EC, FOAM = 0xF6FFFC;

    public Weather(Paint paint) { this.paint = paint; }

    private static float h(int i, int k) { return Cliff.hash(i, k, 57); }

    /** Where a stream is at a height. */
    public interface Bed { float at(float y); }

    /** Water running down from top to bottom, wide to either side of its bed; only what is between y0 and y1. */
    public void water(Bed bed, float wide, float bottom, float top, float y0, float y1, float time, int seed) {
        float a = Math.max(bottom, y0 - 0.4f), b = Math.min(top, y1 + 0.4f), step = 0.16f;
        if (a >= b) return;
        // The rock under it is dark with wet.
        for (int i = (int) Math.floor(a / step); i <= (int) (b / step); i++) {
            float y = i * step;
            if (y < bottom || y > top) continue;
            float lean = (bed.at(y + 0.1f) - bed.at(y - 0.1f)) / 0.2f, q = h(i, seed);
            float side = (i % 3 - 1) * 0.62f * wide + (q - 0.5f) * 0.09f;
            paint.stroke(Paint.KNIFE + (int) (q * 7.9f), bed.at(y) + side, y, (float) Math.atan2(1, lean) + 0.12f * (h(i, seed + 2) - 0.5f), 0.55f + 0.35f * q, wide * (0.85f + 0.4f * h(i, seed + 3)), DEEP, DEEPER, 0.93f, 0.35f);
        }
        // Three lanes of moving strokes: the middle one fastest.
        for (int lane = 0; lane < 3; lane++) {
            float gap = lane == 1 ? 0.17f : 0.24f, run = time * (lane == 1 ? 1.5f : 1.05f + 0.15f * lane);
            for (int i = (int) Math.floor((a + run) / gap); i <= (int) ((b + run) / gap) + 1; i++) {
                float q = h(i, seed + 11 + lane), r = h(i, seed + 31 + lane), y = i * gap - run + 0.1f * r;
                if (y < bottom || y > top || q < 0.12f) continue;
                float ends = Math.min(1, Math.min(y - bottom, top - y) / 0.15f), lean = (bed.at(y + 0.1f) - bed.at(y - 0.1f)) / 0.2f;
                float x = bed.at(y) + wide * ((lane - 1) * 0.62f + 0.42f * (r - 0.5f));
                boolean light = q > 0.72f;
                paint.stroke(light ? Paint.EDGE + (i & 3) : Paint.KNIFE + (i & 7), x, y, (float) Math.atan2(1, lean), 0.24f + 0.26f * r, wide * (light ? 0.13f : 0.30f), light ? FOAM : PALE, light ? PALE : FILM, ends * (light ? 0.95f : 0.72f), 0.7f);
            }
        }
        // Where it lands.
        if (bottom > y0 - 0.3f) for (int i = 0; i < 7; i++) {
            float t = (time * 1.7f + h(i, seed + 60)) % 1, x = bed.at(bottom) + wide * 2.6f * (h(i, seed + 61 + (int) (time * 1.7f + h(i, seed + 60)) % 9) - 0.5f);
            paint.stroke(Paint.DAB + i % 6, x, bottom + 0.02f + 0.16f * t * (1 - t) * 4, 0, 0.05f, 0.04f, FOAM, PALE, 1 - t, 0.7f);
        }
    }

    /** Drops that hang and fall from a wet hold. */
    public void drops(float x, float y, float time, int seed) {
        for (int i = 0; i < 2; i++) {
            float t = (time * 0.9f + h(seed, i)) % 1, fall = Math.max(0, t - 0.45f);
            paint.stroke(Paint.DAB + 1 + i, x + (h(seed, 5 + i) - 0.5f) * 0.14f, y - 0.08f - fall * fall * 1.5f, 1.57f, 0.034f + 0.05f * fall, 0.024f, FOAM, PALE, Math.min(1, t * 4) * (1 - fall * 1.7f), 0.8f);
        }
    }

    /** The air over a view: long strokes and leaves carried by the wind. Blown is how far it has carried them, force -1 to 1 how it blows now. */
    public void wind(float x, float y, float halfW, float halfH, float blown, float force, float time, int leaf, int leafB) {
        float a = Math.min(1, Math.abs(force) * 1.25f);
        if (a < 0.02f) return;
        float w = halfW * 2 + 2.4f, tall = halfH * 2 + 1;
        for (int i = 0; i < 30; i++) {
            float q = h(i, 3), r = h(i, 4), speed = 0.75f + 0.5f * q;
            float px = x - w / 2 + wrap(q * 37 + blown * speed - x + w / 2, w), py = y - tall / 2 + wrap(r * 41 - y + tall / 2, tall);
            py += 0.10f * (float) Math.sin(px * 1.4f + i);
            float shown = Math.max(0, Math.min(1, a * 1.7f - 0.9f * h(i, 6))), edge = Math.min(1, Math.min(px - x + w / 2, x + w / 2 - px) / 0.5f);
            if (shown <= 0) continue;
            float slope = 0.14f * (float) Math.cos(px * 1.4f + i);
            paint.stroke(Paint.EDGE + (i & 3), px, py, slope, (0.35f + 0.9f * r) * (0.35f + 0.65f * a), 0.030f + 0.02f * q, 0xFFFDF2, 0xF3E6E0, 0.62f * shown * edge, 0.5f);
        }
        for (int i = 0; i < 11; i++) {
            float q = h(i, 13), r = h(i, 14), speed = 0.55f + 0.35f * q, px = x - w / 2 + wrap(q * 29 + blown * speed - x + w / 2, w);
            float py = y - tall / 2 + wrap(r * 31 - y + tall / 2, tall) + 0.16f * (float) Math.sin(px * 2.3f + i * 2);
            float shown = Math.min(1, a * 5) * Math.min(1, Math.min(px - x + w / 2, x + w / 2 - px) / 0.5f);
            paint.stroke(Paint.DAB + i % 6, px, py, px * 4 + i, 0.105f, 0.022f + 0.045f * Math.abs((float) Math.sin(px * 3 + i)), i % 2 == 0 ? leaf : leafB, leafB, shown, 0.7f);
        }
    }

    private static float wrap(float v, float w) { return v - w * (float) Math.floor(v / w); }

    /** A strip of cloth on the rock: it hangs when the air is still and stands out in the wind. */
    public void pennant(float x, float y, float force, float time, int a, int b) {
        float px = x, py = y, turn = -1.57f;
        paint.stroke(Paint.DAB + 1, x, y, 0, 0.05f, 0.045f, 0x33202C, 0x5A4450, 1, 0.7f);
        float lift = Math.min(1, Math.abs(force) * 1.5f), side = force < 0 ? -1 : 1;
        for (int i = 0; i < 6; i++) {
            float flap = (0.05f + 0.34f * lift) * (float) Math.sin(time * (2.2f + 13 * lift) - i * 1.25f) * (0.3f + i * 0.16f);
            turn = -1.57f * (1 - lift) + 0.06f * lift + flap;
            float dx = side * (float) Math.cos(turn), dy = (float) Math.sin(turn);
            if (lift < 0.02f) dx = 0.1f * flap;
            float l = 0.085f, wide = 0.105f - 0.012f * i;
            paint.stroke(Paint.KNIFE + (i & 7), px + dx * l / 2, py + dy * l / 2, (float) Math.atan2(dy, dx), l * 1.55f, wide, i % 2 == 0 ? a : b, i % 2 == 0 ? Tint.mix(a, 0xFFFFFF, 0.25f) : Tint.mix(b, 0xFFFFFF, 0.2f), 1, 0.75f);
            px += dx * l;
            py += dy * l;
        }
    }
}
