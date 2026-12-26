package bone.game;

import bone.sim.*;

/** Which sound goes with what happens on the ice. */
final class Sounds {
    private Sounds() { }

    private static float stride;
    private static int roll;

    private static float next() { return U.hash(roll++ * 7 + 1); }

    static void hear(App app, Match m, Play p) {
        for (Match.Event e : m.events) {
            float pan = U.clamp(e.x / 9, -0.7f, 0.7f), r = 0.94f + 0.12f * next();
            switch (e.what) {
                case Match.PASS: app.sound.play("pass", 0.45f + 0.3f * e.force, r, pan); break;
                case Match.SHOT: app.sound.play("shot", 0.75f + 0.25f * e.force, r, pan); break;
                case Match.CATCH: app.sound.play("catch", 0.40f, r, pan); break;
                case Match.SAVE: app.sound.play("save", 0.85f, r, pan); if (e.force > 0.4f) app.sound.play("ooh", 0.35f, r, 0); break;
                case Match.POST: app.sound.play("post", 0.9f, r, pan); app.sound.play("ooh", 0.45f, r, 0); break;
                case Match.WALL: app.sound.play(m.rink.bounce > 0.5f ? "plank" : "snow", 0.25f + 0.6f * e.force, r, pan); break;
                case Match.HIT: app.sound.play("knock", 0.5f + 0.5f * e.force, r, pan); break;
                case Match.STEAL: app.sound.play("pass", 0.4f, r * 1.15f, pan); break;
                case Match.LUNGE: app.sound.play("scrape", 0.45f, r, pan); break;
                case Match.BLOCK: app.sound.play("knock", 0.35f, r * 1.2f, pan); break;
                case Match.SCORED: app.sound.play("net", 0.6f, 1, pan); app.sound.play(e.side == 0 ? "cheer" : "aww", 0.9f, 1, 0); app.sound.play("horn", 0.5f, 1, 0); break;
                case Match.WHISTLE: case Match.FOUL: app.sound.play("whistle", 0.6f, 1, 0); break;
                case Match.DROP: app.sound.play("puck", 0.9f, 1, 0); break;
                case Match.HORN: app.sound.play("horn", 0.7f, 0.8f, 0); break;
                case Match.BACK: app.sound.play("scrape", 0.3f, 1.1f, pan); break;
                default:
            }
        }
        // Blades on ice, stride by stride, of the one the person steers.
        Skater s = m.me;
        if (s == null || m.state != Match.PLAY && m.state != Match.GOAL) return;
        float v = s.speed();
        stride += v * 0.016f;
        if (stride > 2.4f && v > 1.5f) {
            stride = 0;
            app.sound.play("skate" + (int) (next() * 2.99f), 0.10f + 0.03f * v, 0.92f + 0.2f * next(), U.clamp(s.x / 9, -0.6f, 0.6f));
        }
        if (U.len(s.leanX, s.leanZ) > 13 && next() < 0.03f) app.sound.play("scrape", 0.25f, 1.1f, U.clamp(s.x / 9, -0.6f, 0.6f));
    }
}
