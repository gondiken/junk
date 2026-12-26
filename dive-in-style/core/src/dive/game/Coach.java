package dive.game;

import dive.gfx.*;
import dive.sim.*;

/** The trainer: a bearded man in a cloak with a forked stick, as he stands beside athletes on the pots. He says one short thing between dives. */
public final class Coach {
    /** What he says, on one line or two. */
    public String one, two;
    private final Figure him = new Figure();

    Coach() {
        him.who = Figure.COACH;
        him.hat = Figure.BAND;
    }

    void quiet() { one = two = null; }

    void say(String a, String b) {
        one = a;
        two = b;
    }

    /** What is new in a level, said before its first dive until it has been won. */
    static final String[][] NEW = {
        {"HOLD TO CROUCH", "LET GO TO LEAP"}, {"IN THE AIR, HOLD TO SPIN", "LET GO TO STRAIGHTEN"}, {"LAND IN THE WREATH", "FOR 10 MORE"},
        {"STRAIGHT IN PAYS EXTRA", "FLAT PAYS NOTHING"}, {"YOUR RIVAL DIVES FIRST", "THEN BEAT THAT SCORE"},
        {"A SPRINGY PLANK", "LEAPS HIGHER"}, {"THROUGH THE HOOP", "FOR 10 MORE"}, {"THE SEA RISES AND FALLS", "WATCH IT BEFORE YOU LEAP"},
        {"THE WREATH SWIMS", "LEAP WHERE IT WILL BE"}, null,
        {"BACKWARDS PAYS 5 MORE", "USE EACH START ONCE"}, {"CLEAR THE ROCKS", "CROUCH LONGER, JUMP FARTHER"}, {"TWO HOOPS, ONE LEAP", "EACH PAYS 10"},
        {"THE GOLD MIDDLE", "PAYS 20 INSTEAD OF 10"}, null,
        {"SWIPE IN THE AIR TO TWIST", "FOR 10 MORE"}, {"THE MAST SWINGS", "LEAP AS IT SWINGS OUT"}, {"DARK WATER SHOWS LESS", "COUNT YOUR TURNS"}, null, null,
        {"A HANDSTAND PAYS 20 MORE", "AND STARTS HEAD DOWN"}, {"MISS THE GULLS", "EACH ONE COSTS 5"}, null, null, null,
        {"MATCH YOUR PARTNER", "SAME TURNS PAY 20 MORE"}, null, null, {"THREE HOOPS, ONE LEAP", "EACH PAYS 10"}, null,
        {"THE WIND CARRIES YOU", "LEAVE ROOM FOR IT"}, {"NOW IT BLOWS YOU BACK", "JUMP FAR FROM THE ROCKS"}, null, null, null, null, null, null, null, null};

    /** After a dive that did not go in straight: which way it was wrong. */
    static String[] wrong(Dive d) {
        if (d.hitRock) return new String[]{"TOO NEAR THE ROCKS", "CROUCH LONGER"};
        if (d.curled) return new String[]{"STILL CURLED UP", "LET GO SOONER"};
        if (Math.abs(d.entryErr) <= d.spot.clean) return new String[]{"STILL TWISTING", "TWIST SOONER"};
        return d.entryErr > 0 ? new String[]{"TURNED TOO FAR", "LET GO SOONER"} : new String[]{"NOT TURNED FAR ENOUGH", "HOLD A LITTLE LONGER"};
    }

    /** His head on a shard and his words beside it, on a strip of black gloss. in: 0 to 1, as it slides up. */
    void draw(Pen p, float x0, float x1, float foot, float tall, float in, float time) {
        if (one == null || in <= 0) return;
        float e = 1 - (1 - in) * (1 - in), top = foot - tall + (1 - e) * tall * 0.4f, r = tall * 0.46f, was = p.alpha;
        p.alpha *= e;
        p.box(x0 - tall * 0.03f, top - tall * 0.03f, x1 + tall * 0.03f, top + tall * 1.03f, Look.CLAY);
        p.box(x0, top, x1, top + tall, Look.BLACK);
        him.time = time;
        him.face = Figure.CALM;
        face(p, him, x0 + tall * 0.52f, top + tall * 0.5f, r, 0);
        float left = x0 + tall * 1.08f, room = x1 - left - tall * 0.12f, mid = (left + x1 - tall * 0.12f) / 2;
        if (two == null) text(p, one, mid, top + tall * 0.62f, tall * 0.27f, room, Look.WHITE);
        else {
            text(p, one, mid, top + tall * 0.42f, tall * 0.245f, room, Look.WHITE);
            text(p, two, mid, top + tall * 0.82f, tall * 0.245f, room, 0xFFFFD98A);
        }
        p.alpha = was;
    }

    /** Someone's head on a round shard of clay. */
    static void face(Pen p, Figure f, float x, float y, float r, float yaw) {
        p.dot(x, y, r, Look.CLAY);
        p.push();
        p.move(x, y + r * 0.14f);
        p.scale(r * 4.4f, -r * 4.4f);
        f.bust(p, Look.DAY, yaw);
        p.pop();
        p.ring(x, y, r, r * 0.08f, Look.WHITE);
    }

    /** Words no wider than `room`; x is the middle and y the foot. */
    static void text(Pen p, String s, float x, float y, float tall, float room, int col) {
        float t = Math.min(tall, room / Letters.width(s));
        Letters.draw(p, s, x, y - (tall - t) * 0.4f, t, 0.15f, col);
    }

    /** The same with a dark edge, for words that stand on a picture. */
    static void edged(Pen p, String s, float x, float y, float tall, float room, int col) {
        float t = Math.min(tall, room / Letters.width(s));
        Letters.draw(p, s, x, y, t, 0.42f, Look.BLACK);
        Letters.draw(p, s, x, y, t, 0.16f, col);
    }

    // ---- The card in the middle of the border that passes between two pictures --------------------------------------------------------

    /** How far a border has come after t seconds when it rests for `rest` in the middle: 0 to 1, and past 1 when gone. */
    static float sweep(float t, float rest) {
        if (t < 0.31f) return t / 0.62f;
        if (t < 0.31f + rest) return 0.5f;
        return 0.5f + (t - rest - 0.31f) / 0.62f;
    }

    /** Who dives (or null), and up to three lines, the middle one large. */
    static void card(Pen p, float u, int w, int h, Figure who, float yaw, String above, String big, String below, int prize) {
        float e = u * u * (3 - 2 * u), dx = (0.5f - e) * w * 2.5f, y = h * 0.5f, half = w * (who != null ? 0.40f : 0.27f) + (prize >= 0 ? w * 0.10f : 0);
        p.push();
        p.move(dx, 0);
        // As wide as the border itself, so that no edge of it is ever seen inside the picture.
        p.box(-w * 0.10f, y - half, w * 1.10f, y + half, Look.BLACK);
        for (int i = -1; i < 2; i += 2) {
            p.box(-w * 0.10f, y + i * half - w * 0.004f, w * 1.10f, y + i * half + w * 0.004f, Look.CLAY);
            p.box(-w * 0.10f, y + i * (half - w * 0.018f) - w * 0.002f, w * 1.10f, y + i * (half - w * 0.018f) + w * 0.002f, Look.CLAY);
        }
        float at = y - half + w * 0.12f;
        if (above != null) { text(p, above, w * 0.5f, at, w * 0.052f, w * 0.8f, 0xFFD9A070); at += w * 0.03f; }
        if (who != null) {
            face(p, who, w * 0.5f, at + w * 0.12f, w * 0.12f, yaw);
            at += w * 0.27f;
        } else at += w * 0.015f;
        text(p, big, w * 0.5f, at + w * 0.10f, w * 0.100f, w * 0.84f, Look.WHITE);
        at += w * 0.19f;
        if (below != null) text(p, below, w * 0.5f, at, w * 0.052f, w * 0.8f, 0xFFFFD98A);
        if (prize >= 0) {
            at += w * 0.13f;
            float r = w * 0.062f;
            p.dot(w * 0.62f, at, r, Look.CREAM);
            Play.item(p, w * 0.62f, at, r * 0.72f, Gear.PRIZE[prize][0], Gear.PRIZE[prize][1], Look.PALE, 0);
            text(p, "TO WIN", w * 0.42f, at + w * 0.021f, w * 0.042f, w * 0.4f, 0xFFD9A070);
        }
        p.pop();
    }
}
