package chalk.sim;

/** A great one that was made whole, coming to help. */
public final class Helper {
    public static final String[] KIND = {"wool", "piano", "whale", "scorp", "divider"}; private final World w; public final int who; public final Rig rig; public float x, y, t; public int first = -1; public boolean gone; private float gait; private Path keys; private final float hx, hy;
    Helper(World w, int who) { this.w = w; this.who = who; rig = new Rig(w.bones, KIND[who]); Girl g = w.girl; hx = g.x; hy = g.y; x = who == 0 ? g.x - 13 : g.x; y = hy; if (who == 1) { rig.s = .9f; x = g.x - 1; keys = new Path(Path.LINE, 0, World.smooth(new float[]{g.x - .5f, g.y + .02f, g.x + 5, g.y + .6f, g.x + 11, g.y + 1.0f})); keys.mine = true; w.add(keys); } if (who == 2) { rig.s = .7f; y = -4; } if (who == 3) { for (Foe f : w.foes) if (!(f instanceof Great) && Math.abs(f.x - g.x) < 15) f.asleep = true; } pose(); }
    public void step() {
        t += World.DT; if (gone) return; Girl g = w.girl; switch (who) {
            case 0: x += 12 * World.DT; gait += 12 * World.DT * .95f; { float f = w.floor(x); if (f > -90) y += (f - y) * .1f; } for (Foe f : w.foes) if (!f.gone && !(f instanceof Great) && Math.abs(f.x - x - 3) < 2.4f) { f.away(); w.shake = .4f; } if ((int) (x / 3) != (int) ((x - 12 * World.DT) / 3)) w.say(World.STOMP, x, y, .4f); if (x > hx + 34) gone = true; break;
            case 1: y = hy + 3.6f + .2f * (float) Math.sin(t * 6); if (t > 14) { gone = true; keys.dead = true; w.change++; } else if ((int) (t * 4) != (int) ((t - World.DT) * 4) && t < 3) w.say(World.NOTE, x, y, (int) (t * 4)); break;
            case 2: x = hx; y = t < .6f ? -4 + t * 5 : Math.max(-6, -1 - (t - .6f) * 4); if (t > .6f && t - World.DT <= .6f) { w.say(World.SPLASH, x, 0, 2); g.thrown(0, 23); } if (t > 2) gone = true; break;
            case 3: x = g.x - 2.2f; y = g.y + 3.2f; if (t > 9) { gone = true; for (Foe f : w.foes) f.asleep = false; } break;
            default: x = g.x; y = g.y + 1; if (g.dead <= 0) g.safe = Math.max(g.safe, .1f); if (t > 9) gone = true; }
        pose(); }
    /** 1 while it helps, less while it comes and goes. */
    public float there() { float end = who == 0 ? 99 : who == 1 ? 14 : who == 2 ? 2 : 9; return Math.max(0, Math.min(1, Math.min(t * 3, (end - t) * 2))); }
    private void pose() { if (who == 0) { String[] L = {"hf", "ff", "hn", "fn"}; float[] ph = {0, 1.7f, 3.14f, 4.7f}; for (int i = 0; i < 4; i++) { rig.set(L[i] + "u", (float) Math.sin(gait + ph[i]) * .5f); rig.set(L[i] + "l", (i % 2 == 0 ? -1 : 1) * Math.max(0, (float) Math.cos(gait + ph[i])) * .7f); } rig.set("head", -.12f + .05f * (float) Math.sin(gait * 2)); rig.set("t1", .3f); rig.set("t2", .3f); rig.solve(x, y + 4.2f, 0); } else if (who == 1) { rig.set("lid", .4f + .2f * (float) Math.sin(t * 9)); rig.solve(x, y, .1f * (float) Math.sin(t * 5)); } else if (who == 2) rig.solve(x, y, 1.2f); else if (who == 3) rig.solve(x, y, .1f * (float) Math.sin(t * 2)); else { rig.set("pen", .5f); rig.set("pin", -.5f); rig.s = .45f; rig.solve(x, y + .6f, t * 4); } }
}
